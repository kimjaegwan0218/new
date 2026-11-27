package com.example.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// 실제 토스 서버 대신 가짜 TossClient를 쓴다. 기본은 "승인 성공"(아무 일도 안 함).
@SpringBootTest
class PaymentTest {

    @Autowired
    PaymentService payments;

    @Autowired
    ShowService shows;

    @Autowired
    QueueService queue;

    @Autowired
    SeatRepository seatRepo;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PaymentOrderRepository orderRepo;

    @MockitoBean
    TossClient toss;

    Long show;
    List<Long> seats;

    @BeforeEach
    void setUp() {
        show = shows.create("결제 테스트", LocalDateTime.now().plusDays(1), 15000, 1, 5).getId();
        seats = shows.seats(show).stream().map(Seat::getId).toList();
        queue.allow(show, 1L);
        queue.allow(show, 2L);
    }

    @Test
    void 결제가_승인되면_좌석이_예매_완료되고_같은_승인을_다시_불러도_한번만_처리된다() {
        hold(1L, 0, 1);
        PaymentOrder order = payments.createOrder(show, seats.subList(0, 2), 1L);
        assertThat(order.getAmount()).isEqualTo(30000); // 15000원 x 2석, 서버가 계산

        payments.confirm("pk_1", order.getOrderId(), 30000, 1L);
        assertThat(status(0)).isEqualTo(Seat.Status.RESERVED);
        assertThat(status(1)).isEqualTo(Seat.Status.RESERVED);

        PaymentOrder again = payments.confirm("pk_1", order.getOrderId(), 30000, 1L);
        assertThat(again.getStatus()).isEqualTo(PaymentOrder.Status.DONE);
        verify(toss, times(1)).confirm("pk_1", order.getOrderId(), 30000);
    }

    @Test
    void 금액을_조작하면_토스에_보내지_않고_거절한다() {
        hold(1L, 0);
        PaymentOrder order = payments.createOrder(show, seats.subList(0, 1), 1L);
        assertThatThrownBy(() -> payments.confirm("pk_2", order.getOrderId(), 100, 1L)).hasMessageContaining("금액");
        verify(toss, never()).confirm(anyString(), anyString(), anyLong());
        assertThat(status(0)).isEqualTo(Seat.Status.HELD);
    }

    @Test
    void 남의_주문은_승인할_수_없다() {
        hold(1L, 0);
        PaymentOrder order = payments.createOrder(show, seats.subList(0, 1), 1L);
        assertThatThrownBy(() -> payments.confirm("pk_3", order.getOrderId(), 15000, 2L)).hasMessageContaining("찾을 수 없어요");
        verify(toss, never()).confirm(anyString(), anyString(), anyLong());
    }

    @Test
    void 남이_잡은_좌석으로는_주문을_만들_수_없다() {
        hold(1L, 0);
        assertThatThrownBy(() -> payments.createOrder(show, seats.subList(0, 1), 2L)).hasMessageContaining("내가 고른 좌석이 아니에요");
    }

    @Test
    void 토스가_거절하면_주문은_실패하고_좌석은_선택된_채로_남는다() {
        doThrow(new TossClient.TossException("REJECT_CARD_COMPANY", "카드사 거절"))
                .when(toss).confirm(anyString(), anyString(), anyLong());
        hold(1L, 0);
        PaymentOrder order = payments.createOrder(show, seats.subList(0, 1), 1L);

        assertThatThrownBy(() -> payments.confirm("pk_4", order.getOrderId(), 15000, 1L)).hasMessageContaining("카드사 거절");
        assertThat(status(0)).isEqualTo(Seat.Status.HELD);
        assertThatThrownBy(() -> payments.confirm("pk_4", order.getOrderId(), 15000, 1L)).hasMessageContaining("이미 처리");
    }

    @Test
    void 승인_사이에_좌석을_잃으면_결제를_취소한다() {
        hold(1L, 0);
        PaymentOrder order = payments.createOrder(show, seats.subList(0, 1), 1L);
        // 토스 승인 중에 선택 시간이 끝나 다른 사람이 좌석을 가져간 상황을 흉내 낸다
        doAnswer(inv -> {
            jdbc.update("update seat set held_until = ? where id = ?", LocalDateTime.now().minusSeconds(1), seats.get(0));
            shows.hold(show, seats.get(0), 2L);
            return null;
        }).when(toss).confirm(anyString(), anyString(), anyLong());

        assertThatThrownBy(() -> payments.confirm("pk_5", order.getOrderId(), 15000, 1L)).hasMessageContaining("취소");
        verify(toss).cancel(eq("pk_5"), anyString());
        assertThat(seatRepo.findById(seats.get(0)).orElseThrow().getHeldBy()).isEqualTo(2L);
    }

    @Test
    void 좌석을_잃었는데_환불까지_실패하면_수동_환불이_필요하다고_기록한다() {
        hold(1L, 0);
        PaymentOrder order = payments.createOrder(show, seats.subList(0, 1), 1L);
        doAnswer(inv -> {
            jdbc.update("update seat set held_until = ? where id = ?", LocalDateTime.now().minusSeconds(1), seats.get(0));
            shows.hold(show, seats.get(0), 2L);
            return null;
        }).when(toss).confirm(anyString(), anyString(), anyLong());
        doThrow(new TossClient.TossException("PROVIDER_ERROR", "토스 오류")).when(toss).cancel(anyString(), anyString());

        assertThatThrownBy(() -> payments.confirm("pk_6", order.getOrderId(), 15000, 1L)).hasMessageContaining("직접 환불");
        PaymentOrder saved = orderRepo.findByOrderId(order.getOrderId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(PaymentOrder.Status.FAILED);
        assertThat(saved.getFailReason()).contains("수동 환불 필요");
        assertThat(saved.getPaymentKey()).isEqualTo("pk_6");
    }

    private void hold(Long member, int... indexes) {
        for (int i : indexes) {
            shows.hold(show, seats.get(i), member);
        }
    }

    private Seat.Status status(int index) {
        return seatRepo.findById(seats.get(index)).orElseThrow().getStatus();
    }
}
