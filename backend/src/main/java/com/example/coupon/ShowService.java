package com.example.coupon;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ShowService {

    static final int HOLD_MINUTES = 5;
    static final int MAX_SEATS_PER_MEMBER = 4;

    private final ShowRepository shows;
    private final SeatRepository seats;
    private final QueueService queue;

    public ShowService(ShowRepository shows, SeatRepository seats, QueueService queue) {
        this.shows = shows;
        this.seats = seats;
        this.queue = queue;
    }

    // rows x cols 좌석을 A1, A2 ... 처럼 만든다.
    @Transactional
    public Show create(String title, LocalDateTime startsAt, int rows, int cols) {
        Show show = shows.save(new Show(title, startsAt));
        List<Seat> list = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 1; c <= cols; c++) {
                list.add(new Seat(show.getId(), (char) ('A' + r) + String.valueOf(c)));
            }
        }
        seats.saveAll(list);
        return show;
    }

    @Transactional(readOnly = true)
    public Show get(Long showId) {
        return shows.findById(showId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "공연이 없어요"));
    }

    @Transactional(readOnly = true)
    public List<Show> list() {
        return shows.findAll();
    }

    @Transactional(readOnly = true)
    public List<Seat> seats(Long showId) {
        get(showId);
        return seats.findByShowIdOrderById(showId);
    }

    @Transactional
    public void hold(Long showId, Long seatId, Long memberId) {
        requirePass(showId, memberId);
        LocalDateTime now = LocalDateTime.now();
        // shortcut: 같은 사람이 동시에 여러 좌석을 누르면 4석 제한을 잠깐 넘길 수 있다. 엄격히 막으려면 회원별 락이나 카운터를 추가.
        if (seats.countMine(showId, memberId, now) >= MAX_SEATS_PER_MEMBER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "한 공연에 " + MAX_SEATS_PER_MEMBER + "석까지만 고를 수 있어요");
        }
        if (seats.hold(showId, seatId, memberId, now, now.plusMinutes(HOLD_MINUTES)) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 선택된 좌석이에요");
        }
    }

    // 가짜 결제: 실제 결제(PG) 없이 바로 예매 완료로 바꾼다.
    @Transactional
    public void confirm(Long showId, Long seatId, Long memberId) {
        requirePass(showId, memberId);
        if (seats.confirm(showId, seatId, memberId, LocalDateTime.now()) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "선택 시간(5분)이 지났거나 내가 고른 좌석이 아니에요");
        }
    }

    @Transactional
    public void cancel(Long showId, Long seatId, Long memberId) {
        if (seats.cancel(showId, seatId, memberId) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "취소할 수 있는 좌석이 아니에요");
        }
    }

    @Transactional(readOnly = true)
    public List<Seat> mine(Long memberId) {
        return seats.findMine(memberId, LocalDateTime.now());
    }

    private void requirePass(Long showId, Long memberId) {
        if (!queue.hasPass(showId, memberId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "대기열을 먼저 통과해 주세요");
        }
    }
}
