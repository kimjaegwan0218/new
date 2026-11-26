package com.example.coupon;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDateTime;

// 발급 한 건 = 한 행. 이 행 수가 실제로 나간 쿠폰 수다.
@Entity
public class IssuedCoupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long couponId;
    private Long userId;
    private LocalDateTime issuedAt = LocalDateTime.now();

    protected IssuedCoupon() {
    }

    public IssuedCoupon(Long couponId, Long userId) {
        this.couponId = couponId;
        this.userId = userId;
    }

    public Long getId() { return id; }
}
