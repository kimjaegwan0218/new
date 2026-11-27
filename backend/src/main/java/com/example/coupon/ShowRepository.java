package com.example.coupon;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShowRepository extends JpaRepository<Show, Long> {

    // 아직 시작하지 않은 공연만 (지난 공연의 대기열은 돌릴 필요가 없다)
    List<Show> findByStartsAtAfter(LocalDateTime time);
}
