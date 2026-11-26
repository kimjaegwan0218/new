package com.example.coupon;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    // SELECT ... FOR UPDATE: 트랜잭션이 끝날 때까지 다른 요청은 이 쿠폰 행을 읽으려다 줄을 선다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Coupon c where c.id = :id")
    Optional<Coupon> findByIdForUpdate(Long id);

    // 값을 읽어 오지 않고 DB 안에서 바로 +1 하므로 서로 덮어쓰지 않는다.
    @Modifying
    @Query("update Coupon c set c.issuedQuantity = c.issuedQuantity + 1 where c.id = :id")
    void increaseIssued(Long id);
}
