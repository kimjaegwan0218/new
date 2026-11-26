package com.example.coupon;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

// AVAILABLE(빈 좌석) → HELD(누가 골라서 5분간 잡아 둠) → RESERVED(결제 완료)
// HELD인데 heldUntil이 지났으면 빈 좌석과 같다. 그래서 만료 정리 스케줄러 없이도 결과가 맞다.
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"showId", "seatNo"}))
public class Seat {

    public enum Status { AVAILABLE, HELD, RESERVED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long showId;
    private String seatNo; // 예: A1

    @Enumerated(EnumType.STRING)
    private Status status = Status.AVAILABLE;

    private Long heldBy; // 잡은 사람 = 예매한 사람 (회원 id)
    private LocalDateTime heldUntil;

    protected Seat() {
    }

    public Seat(Long showId, String seatNo) {
        this.showId = showId;
        this.seatNo = seatNo;
    }

    // 화면에 보여 줄 상태: 만료된 HELD는 AVAILABLE로 본다.
    public Status effectiveStatus(LocalDateTime now) {
        return status == Status.HELD && heldUntil.isBefore(now) ? Status.AVAILABLE : status;
    }

    public Long getId() { return id; }
    public Long getShowId() { return showId; }
    public String getSeatNo() { return seatNo; }
    public Status getStatus() { return status; }
    public Long getHeldBy() { return heldBy; }
    public LocalDateTime getHeldUntil() { return heldUntil; }
}
