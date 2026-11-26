package com.example.coupon;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {

    Optional<PaymentOrder> findByOrderId(String orderId);

    // READY → IN_PROGRESS 는 한 요청만 성공한다. 새로고침·더블클릭으로 승인이 두 번 나가는 것을 막는다.
    @Modifying
    @Query("""
            update PaymentOrder p set p.status = com.example.coupon.PaymentOrder.Status.IN_PROGRESS
            where p.orderId = :orderId and p.status = com.example.coupon.PaymentOrder.Status.READY
            """)
    int start(String orderId);
}
