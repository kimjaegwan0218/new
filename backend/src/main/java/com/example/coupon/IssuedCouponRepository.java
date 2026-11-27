package com.example.coupon;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface IssuedCouponRepository extends JpaRepository<IssuedCoupon, Long> {
    long countByCouponId(Long couponId);

    boolean existsByCouponIdAndUserId(Long couponId, Long userId);

    List<IssuedCoupon> findByUserIdOrderByIdDesc(Long userId);

    // 쿠폰별 발급 행 수를 쿼리 한 번으로: [couponId, count]
    @Query("select i.couponId, count(i) from IssuedCoupon i group by i.couponId")
    List<Object[]> countByCoupon();
}
