package com.example.coupon;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IssuedCouponRepository extends JpaRepository<IssuedCoupon, Long> {
    long countByCouponId(Long couponId);

    boolean existsByCouponIdAndUserId(Long couponId, Long userId);
}
