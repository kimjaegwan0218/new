package com.example.coupon;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

// 결제 주문 한 건. 금액은 서버가 계산해서 여기 저장하고, 토스 승인 때 이 값과 비교한다.
// READY(결제창 열기 전) → IN_PROGRESS(토스 승인 요청 중) → DONE(승인·좌석 확정) / FAILED(토스 거절) / CANCELED(승인됐지만 좌석을 잃어 환불)
@Entity
public class PaymentOrder {

    public enum Status { READY, IN_PROGRESS, DONE, FAILED, CANCELED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String orderId;

    private Long memberId;
    private Long showId;
    private String seatIds; // "3,4" 처럼 쉼표로
    private long amount;
    private String orderName;

    @Enumerated(EnumType.STRING)
    private Status status = Status.READY;

    private String paymentKey;
    private String failReason;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime approvedAt;

    protected PaymentOrder() {
    }

    public PaymentOrder(String orderId, Long memberId, Long showId, List<Long> seatIds, long amount, String orderName) {
        this.orderId = orderId;
        this.memberId = memberId;
        this.showId = showId;
        this.seatIds = String.join(",", seatIds.stream().map(String::valueOf).toList());
        this.amount = amount;
        this.orderName = orderName;
    }

    public List<Long> seatIdList() {
        return Arrays.stream(seatIds.split(",")).map(Long::valueOf).toList();
    }

    public void done(String paymentKey) {
        this.status = Status.DONE;
        this.paymentKey = paymentKey;
        this.approvedAt = LocalDateTime.now();
    }

    public void fail(Status status, String paymentKey, String reason) {
        this.status = status;
        this.paymentKey = paymentKey;
        this.failReason = reason;
    }

    public String getOrderId() { return orderId; }
    public Long getMemberId() { return memberId; }
    public Long getShowId() { return showId; }
    public long getAmount() { return amount; }
    public String getOrderName() { return orderName; }
    public Status getStatus() { return status; }
    public String getPaymentKey() { return paymentKey; }
    public String getFailReason() { return failReason; }
}
