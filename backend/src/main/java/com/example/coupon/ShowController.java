package com.example.coupon;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ShowController {

    private final ShowService service;
    private final QueueService queue;

    public ShowController(ShowService service, QueueService queue) {
        this.service = service;
        this.queue = queue;
    }

    record CreateRequest(@NotBlank String title, @NotNull LocalDateTime startsAt,
            @Min(100) @Max(1_000_000) int price, @Min(1) @Max(26) int rows, @Min(1) @Max(30) int cols) {}

    @PostMapping("/api/shows")
    public Map<String, Object> create(@Valid @RequestBody CreateRequest req) {
        return view(service.create(req.title(), req.startsAt(), req.price(), req.rows(), req.cols()));
    }

    @GetMapping("/api/shows")
    public List<Map<String, Object>> list() {
        return service.list().stream().map(this::view).toList();
    }

    // 로그인 안 해도 볼 수 있다. 로그인했으면 내 좌석에 mine=true 표시.
    @GetMapping("/api/shows/{id}/seats")
    public List<Map<String, Object>> seats(@PathVariable Long id, @AuthenticationPrincipal Long memberId) {
        LocalDateTime now = LocalDateTime.now();
        return service.seats(id).stream().map(s -> {
            Seat.Status status = s.effectiveStatus(now);
            Map<String, Object> m = new HashMap<>();
            m.put("id", s.getId());
            m.put("seatNo", s.getSeatNo());
            m.put("status", status.name());
            m.put("mine", status != Seat.Status.AVAILABLE && memberId != null && Objects.equals(s.getHeldBy(), memberId));
            if (status == Seat.Status.HELD) {
                m.put("heldUntil", s.getHeldUntil().toString());
            }
            return m;
        }).toList();
    }

    @PostMapping("/api/shows/{id}/queue")
    public Map<String, Object> enterQueue(@PathVariable Long id, @AuthenticationPrincipal Long memberId) {
        // 대기열 tick은 시작 전 공연만 돈다. 시작한 공연에 줄을 세우면 영원히 입장하지 못한다.
        if (!service.get(id).getStartsAt().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 시작한 공연이에요");
        }
        return queue.enter(id, memberId);
    }

    @GetMapping("/api/shows/{id}/queue")
    public Map<String, Object> queueStatus(@PathVariable Long id, @AuthenticationPrincipal Long memberId) {
        return queue.status(id, memberId);
    }

    @PostMapping("/api/shows/{id}/seats/{seatId}/hold")
    public void hold(@PathVariable Long id, @PathVariable Long seatId, @AuthenticationPrincipal Long memberId) {
        service.hold(id, seatId, memberId);
    }

    @DeleteMapping("/api/shows/{id}/seats/{seatId}/hold")
    public void cancel(@PathVariable Long id, @PathVariable Long seatId, @AuthenticationPrincipal Long memberId) {
        service.cancel(id, seatId, memberId);
    }

    @GetMapping("/api/me/reservations")
    public List<Map<String, Object>> myReservations(@AuthenticationPrincipal Long memberId) {
        List<Seat> mine = service.mine(memberId);
        Map<Long, String> titles = service.titles(mine.stream().map(Seat::getShowId).distinct().toList());
        return mine.stream().map(s -> {
            Map<String, Object> m = new HashMap<>();
            m.put("showId", s.getShowId());
            m.put("title", titles.get(s.getShowId()));
            m.put("seatId", s.getId());
            m.put("seatNo", s.getSeatNo());
            m.put("status", s.getStatus().name());
            if (s.getStatus() == Seat.Status.HELD) {
                m.put("heldUntil", s.getHeldUntil().toString());
            }
            return m;
        }).toList();
    }

    private Map<String, Object> view(Show s) {
        return Map.of("id", s.getId(), "title", s.getTitle(), "startsAt", s.getStartsAt().toString(), "price", s.getPrice());
    }
}
