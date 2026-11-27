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
    // 수량 조건도 함께 건다: Redis 재고가 실제보다 많아져도(예전 스냅샷으로 복구 등) DB가 초과 발급을 막는 마지막 안전망.
    // 반환값 = 바뀐 행 수 (0이면 이미 다 나감)
    @Modifying
    @Query("update Coupon c set c.issuedQuantity = c.issuedQuantity + 1 where c.id = :id and c.issuedQuantity < c.totalQuantity")
    int increaseIssued(Long id);
}
