package com.example.coupon;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

// 발급 한 건 = 한 행. 이 행 수가 실제로 나간 쿠폰 수다.
// (쿠폰, 사용자) 유니크: 어떤 전략이 뚫려도 같은 사람이 두 번 받는 것만은 DB가 막는 마지막 안전망.
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"couponId", "userId"}))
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
    public Long getCouponId() { return couponId; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
}
