package com.example.coupon;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

// 공연 한 회차. 좌석은 Seat 테이블에 따로 있다.
@Entity
@Table(name = "shows") // SHOW는 MySQL 예약어라 테이블 이름으로 쓸 수 없다
public class Show {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private LocalDateTime startsAt;

    protected Show() {
    }

    public Show(String title, LocalDateTime startsAt) {
        this.title = title;
        this.startsAt = startsAt;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public LocalDateTime getStartsAt() { return startsAt; }
}
