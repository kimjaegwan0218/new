package com.example.coupon;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

// 토스 결제 흐름: 주문 만들기(금액은 서버가 계산) → 결제창 → successUrl → 승인(금액 재확인 후 토스 호출) → 좌석 확정
// 토스 HTTP 호출 동안 DB 트랜잭션을 열어 두지 않으려고 @Transactional 대신 짧은 TransactionTemplate 블록을 쓴다.
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    static final int PAY_MINUTES = 10; // 결제창에서 머무를 수 있는 시간 (토스 승인 제한도 10분)

    private final PaymentOrderRepository orders;
    private final SeatRepository seats;
    private final ShowService shows;
    private final TossClient toss;
    private final TransactionTemplate tx;

    public PaymentService(PaymentOrderRepository orders, SeatRepository seats, ShowService shows, TossClient toss,
            TransactionTemplate tx) {
        this.orders = orders;
        this.seats = seats;
        this.shows = shows;
        this.toss = toss;
        this.tx = tx;
    }

    public PaymentOrder createOrder(Long showId, List<Long> seatIds, Long memberId) {
        shows.requirePass(showId, memberId);
        List<Long> ids = seatIds.stream().distinct().toList();
        Show show = shows.get(showId);
        return tx.execute(s -> {
            LocalDateTime now = LocalDateTime.now();
            // 모두 내가 잡고 있는 좌석일 때만 결제 시간만큼 연장된다.
            if (seats.extendHold(showId, ids, memberId, now, now.plusMinutes(PAY_MINUTES)) != ids.size()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "선택 시간(5분)이 지났거나 내가 고른 좌석이 아니에요");
            }
            String seatNos = String.join(", ", seats.findAllById(ids).stream().map(Seat::getSeatNo).toList());
            String name = (show.getTitle() + " " + seatNos);
            return orders.save(new PaymentOrder(UUID.randomUUID().toString(), memberId, showId, ids,
                    (long) show.getPrice() * ids.size(), name.length() > 100 ? name.substring(0, 100) : name));
        });
    }

    // successUrl로 돌아온 화면이 부른다. 같은 주문을 두 번 불러도 결과는 한 번만 반영된다.
    public PaymentOrder confirm(String paymentKey, String orderId, long amount, Long memberId) {
        PaymentOrder order = orders.findByOrderId(orderId)
                .filter(o -> Objects.equals(o.getMemberId(), memberId)) // 남의 주문은 없는 것처럼
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "주문을 찾을 수 없어요"));
        if (order.getStatus() == PaymentOrder.Status.DONE && paymentKey.equals(order.getPaymentKey())) {
            return order; // 이미 끝난 결제를 다시 확인한 것
        }
        // 브라우저 주소의 amount는 사용자가 고칠 수 있다. 서버에 저장한 금액과 다르면 토스에 보내지도 않는다.
        if (amount != order.getAmount()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "결제 금액이 주문 금액과 달라요");
        }
        if (Boolean.FALSE.equals(tx.execute(s -> orders.start(orderId) == 1))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 처리했거나 처리 중인 주문이에요");
        }

        // shortcut: 네트워크 오류로 토스 응답을 못 받으면 주문이 IN_PROGRESS로 남는다. 운영에서는 토스 결제 조회 API로 상태를 맞추는 작업이 필요.
        try {
            toss.confirm(paymentKey, orderId, order.getAmount());
        } catch (TossClient.TossException e) {
            finish(orderId, PaymentOrder.Status.FAILED, paymentKey, e.code + ": " + e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "결제가 승인되지 않았어요 (" + e.getMessage() + ")");
        }

        // 승인됐다(돈이 나갔다). 좌석을 확정하고, 그 사이 좌석을 잃었거나 DB 오류가 나면 결제를 취소(환불)한다.
        Boolean reserved;
        try {
            reserved = tx.execute(s -> {
                List<Long> ids = order.seatIdList();
                if (seats.reserve(ids, memberId) != ids.size()) {
                    s.setRollbackOnly();
                    return false;
                }
                PaymentOrder o = orders.findByOrderId(orderId).orElseThrow();
                o.done(paymentKey);
                return true;
            });
        } catch (RuntimeException e) {
            log.error("결제 승인 후 좌석 확정 실패 orderId={} paymentKey={}", orderId, paymentKey, e);
            reserved = false;
        }
        if (!Boolean.TRUE.equals(reserved)) {
            refund(orderId, paymentKey);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "좌석 선택 시간이 지나 결제를 취소했어요. 다시 선택해 주세요");
        }
        return orders.findByOrderId(orderId).orElseThrow();
    }

    // 환불이 실패해도 "돈은 나갔는데 아무 기록 없음"이 되지 않게, 수동 환불이 필요하다고 주문과 로그에 남긴다.
    private void refund(String orderId, String paymentKey) {
        try {
            toss.cancel(paymentKey, "좌석 선택 시간이 지나 예매할 수 없음");
        } catch (RuntimeException e) {
            log.error("자동 환불 실패, 수동 환불 필요 orderId={} paymentKey={}", orderId, paymentKey, e);
            try {
                finish(orderId, PaymentOrder.Status.FAILED, paymentKey, "환불 실패 - 수동 환불 필요: " + e.getMessage());
            } catch (RuntimeException dbError) {
                log.error("주문 상태 저장도 실패 orderId={}", orderId, dbError); // 이 로그가 마지막 기록
            }
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "결제는 됐지만 예매를 확정하지 못했어요. 자동 환불에 실패해 직접 환불해 드릴게요 (주문번호 " + orderId + ")");
        }
        finish(orderId, PaymentOrder.Status.CANCELED, paymentKey, "좌석을 잃어 결제를 취소함");
    }

    public Map<String, Object> view(PaymentOrder o) {
        return Map.of("orderId", o.getOrderId(), "orderName", o.getOrderName(), "amount", o.getAmount(),
                "status", o.getStatus().name(), "showId", o.getShowId());
    }

    private void finish(String orderId, PaymentOrder.Status status, String paymentKey, String reason) {
        tx.executeWithoutResult(s -> orders.findByOrderId(orderId).orElseThrow().fail(status, paymentKey, reason));
    }
}
