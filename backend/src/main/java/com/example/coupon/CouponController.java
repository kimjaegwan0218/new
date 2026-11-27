package com.example.coupon;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponService service;
    private final RedisCouponIssuer redisIssuer;

    public CouponController(CouponService service, RedisCouponIssuer redisIssuer) {
        this.service = service;
        this.redisIssuer = redisIssuer;
    }

    record CreateRequest(@NotBlank String name, @Min(1) int totalQuantity) {}

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody CreateRequest req) {
        Coupon coupon = service.create(req.name(), req.totalQuantity());
        redisIssuer.initStock(coupon);
        return view(coupon, 0);
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        Map<Long, Long> rows = service.issuedRowsByCoupon();
        return service.list().stream().map(c -> view(c, rows.getOrDefault(c.getId(), 0L))).toList();
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable Long id) {
        return view(service.get(id), service.issuedRows(id));
    }

    @PostMapping("/{id}/issue")
    public void issue(@PathVariable Long id, @RequestParam(defaultValue = "redis-atomic") String strategy,
            @AuthenticationPrincipal Long memberId) { // 받는 사람 = 로그인한 회원. 요청 본문의 값은 믿지 않는다.
        switch (strategy) {
            case "none" -> service.issue(id, memberId);
            case "db-lock" -> service.issueWithDbLock(id, memberId);
            case "redis-lock" -> redisIssuer.issueWithLock(id, memberId);
            case "redis-atomic" -> redisIssuer.issueAtomic(id, memberId);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "strategy는 none, db-lock, redis-lock, redis-atomic 중 하나예요");
        }
    }

    // 유니크 제약 위반 = 같은 사람이 두 번 받으려 한 것
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, Object> duplicate() {
        return Map.of("status", 409, "error", "Conflict", "message", "이미 받은 쿠폰이에요");
    }

    // issuedQuantity(숫자 컬럼)와 issuedRows(실제 발급 행 수)가 다르면 동시성 버그가 난 것이다.
    private Map<String, Object> view(Coupon c, long issuedRows) {
        return Map.of(
                "id", c.getId(),
                "name", c.getName(),
                "totalQuantity", c.getTotalQuantity(),
                "issuedQuantity", c.getIssuedQuantity(),
                "remaining", Math.max(0, c.getTotalQuantity() - c.getIssuedQuantity()),
                "issuedRows", issuedRows);
    }
}
