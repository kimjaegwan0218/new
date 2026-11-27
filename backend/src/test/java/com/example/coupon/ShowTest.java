package com.example.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

// H2 + 실제 Redis. 회원 id는 그냥 숫자로 쓴다 (로그인 검사는 AuthTest에서 한다).
@SpringBootTest
class ShowTest {

    @Autowired
    ShowService service;

    @Autowired
    QueueService queue;

    @Autowired
    StringRedisTemplate redis;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ShowController controller;

    @BeforeEach
    void clearTestQueues() {
        // H2는 실행할 때마다 공연 id가 1부터 다시 시작하므로, 지난 실행의 대기열 키를 지운다.
        redis.delete(redis.keys("test:coupon:queue:*"));
    }

    @Test
    void 좌석을_잡으면_다른_사람은_잡을_수_없다() {
        Long show = newShow();
        Long seat = firstSeat(show);
        pass(show, 1L, 2L);

        service.hold(show, seat, 1L);
        assertThatThrownBy(() -> service.hold(show, seat, 2L)).hasMessageContaining("이미 선택된");
        assertThatThrownBy(() -> service.cancel(show, seat, 2L)).hasMessageContaining("취소할 수 있는"); // 남의 좌석은 취소 불가
        assertThat(service.mine(1L)).filteredOn(x -> x.getId().equals(seat))
                .extracting(Seat::getStatus).containsExactly(Seat.Status.HELD);
        // 결제(토스) 흐름은 PaymentTest에서 확인한다.
    }

    @Test
    void 대기열을_통과하지_않으면_좌석을_잡을_수_없다() {
        Long show = newShow();
        assertThatThrownBy(() -> service.hold(show, firstSeat(show), 1L)).hasMessageContaining("대기열");
    }

    @Test
    void 선택_시간이_지난_좌석은_다른_사람이_잡을_수_있다() {
        Long show = newShow();
        Long seat = firstSeat(show);
        pass(show, 1L, 2L);
        service.hold(show, seat, 1L);

        jdbc.update("update seat set held_until = ? where id = ?", LocalDateTime.now().minusSeconds(1), seat); // 5분 지난 척

        service.hold(show, seat, 2L);
        assertThat(service.mine(1L)).noneMatch(x -> x.getId().equals(seat)); // 늦은 1번에게서는 사라진다
    }

    @Test
    void 선택을_취소하면_다시_빈_좌석이_된다() {
        Long show = newShow();
        Long seat = firstSeat(show);
        pass(show, 1L, 2L);
        service.hold(show, seat, 1L);
        service.cancel(show, seat, 1L);
        service.hold(show, seat, 2L);
    }

    @Test
    void 한_사람은_한_공연에_4석까지만() {
        Long show = newShow();
        pass(show, 1L);
        List<Seat> seats = service.seats(show);
        for (int i = 0; i < 4; i++) {
            service.hold(show, seats.get(i).getId(), 1L);
        }
        assertThatThrownBy(() -> service.hold(show, seats.get(4).getId(), 1L)).hasMessageContaining("4석");
    }

    @Test
    void 천명이_같은_좌석을_동시에_잡으면_한명만_성공한다() throws Exception {
        Long show = newShow();
        Long seat = firstSeat(show);
        int requests = 1000;
        for (long m = 1; m <= requests; m++) {
            queue.allow(show, m);
        }
        AtomicInteger success = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(32);
        CountDownLatch done = new CountDownLatch(requests);
        long start = System.nanoTime();
        for (long m = 1; m <= requests; m++) {
            long memberId = m;
            pool.submit(() -> {
                try {
                    service.hold(show, seat, memberId);
                    success.incrementAndGet();
                } catch (Exception ignored) {
                    // 이미 선택된 좌석 = 정상
                } finally {
                    done.countDown();
                }
            });
        }
        done.await();
        pool.shutdown();
        System.out.printf("[좌석] 1000명 동시 → 성공 %d명, %dms%n", success.get(), (System.nanoTime() - start) / 1_000_000);
        assertThat(success.get()).isEqualTo(1);
    }

    @Test
    void 대기열은_들어온_순서대로_순번을_주고_tick마다_batch_size명씩_입장시킨다() {
        Long show = newShow();
        for (long m = 1; m <= 200; m++) {
            queue.enter(show, m);
        }
        queue.enter(show, 7L); // 다시 눌러도 순번이 그대로
        List<Object> ranks = new ArrayList<>();
        for (long m = 1; m <= 200; m++) {
            ranks.add(queue.status(show, m).get("rank"));
        }
        assertThat(ranks).doesNotHaveDuplicates().hasSize(200);
        assertThat(queue.status(show, 1L).get("rank")).isEqualTo(1L);
        assertThat(queue.status(show, 200L).get("rank")).isEqualTo(200L);

        queue.tick();

        for (long m = 1; m <= 50; m++) {
            assertThat(queue.status(show, m).get("status")).isEqualTo("ALLOWED");
        }
        assertThat(queue.status(show, 51L)).containsEntry("status", "WAITING").containsEntry("rank", 1L);
    }

    @Test
    void 이미_시작한_공연에는_줄을_설_수_없다() {
        Long show = service.create("지난 공연", LocalDateTime.now().minusMinutes(1), 10000, 1, 1).getId();
        assertThatThrownBy(() -> controller.enterQueue(show, 1L)).hasMessageContaining("이미 시작한");
        assertThat(queue.status(show, 1L)).containsEntry("status", "NONE");
    }

    private Long newShow() {
        return service.create("테스트 공연", LocalDateTime.now().plusDays(1), 10000, 2, 5).getId();
    }

    private Long firstSeat(Long show) {
        return service.seats(show).get(0).getId();
    }

    private void pass(Long show, Long... members) {
        for (Long m : members) {
            queue.allow(show, m);
        }
    }
}
