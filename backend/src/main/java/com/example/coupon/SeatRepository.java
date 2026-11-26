package com.example.coupon;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByShowIdOrderById(Long showId);

    // 조건부 UPDATE 한 번으로 "비어 있으면 내가 잡는다"를 처리한다.
    // DB는 같은 행의 UPDATE를 한 번에 하나씩 처리하므로, 동시에 1000명이 와도 조건을 통과하는 건 1명뿐이다.
    // 반환값 = 바뀐 행 수 (1이면 성공, 0이면 이미 누가 잡음)
    @Modifying
    @Query("""
            update Seat s set s.status = com.example.coupon.Seat.Status.HELD, s.heldBy = :memberId, s.heldUntil = :until
            where s.id = :seatId and s.showId = :showId
              and (s.status = com.example.coupon.Seat.Status.AVAILABLE
                   or (s.status = com.example.coupon.Seat.Status.HELD and s.heldUntil < :now))
            """)
    int hold(Long showId, Long seatId, Long memberId, LocalDateTime now, LocalDateTime until);

    // 내가 잡았고 아직 5분이 안 지난 좌석만 결제 완료로 바꾼다.
    @Modifying
    @Query("""
            update Seat s set s.status = com.example.coupon.Seat.Status.RESERVED
            where s.id = :seatId and s.showId = :showId and s.heldBy = :memberId
              and s.status = com.example.coupon.Seat.Status.HELD and s.heldUntil >= :now
            """)
    int confirm(Long showId, Long seatId, Long memberId, LocalDateTime now);

    @Modifying
    @Query("""
            update Seat s set s.status = com.example.coupon.Seat.Status.AVAILABLE, s.heldBy = null, s.heldUntil = null
            where s.id = :seatId and s.showId = :showId and s.heldBy = :memberId
              and s.status = com.example.coupon.Seat.Status.HELD
            """)
    int cancel(Long showId, Long seatId, Long memberId);

    // 이 공연에서 내가 가진 좌석 수 (결제 완료 + 아직 유효한 선택)
    @Query("""
            select count(s) from Seat s
            where s.showId = :showId and s.heldBy = :memberId
              and (s.status = com.example.coupon.Seat.Status.RESERVED
                   or (s.status = com.example.coupon.Seat.Status.HELD and s.heldUntil >= :now))
            """)
    long countMine(Long showId, Long memberId, LocalDateTime now);

    @Query("""
            select s from Seat s
            where s.heldBy = :memberId
              and (s.status = com.example.coupon.Seat.Status.RESERVED
                   or (s.status = com.example.coupon.Seat.Status.HELD and s.heldUntil >= :now))
            order by s.showId, s.id
            """)
    List<Seat> findMine(Long memberId, LocalDateTime now);
}
