package com.example.coupon;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponService service;

    public CouponController(CouponService service) {
        this.service = service;
    }

    record CreateRequest(@NotBlank String name, @Min(1) int totalQuantity) {}

    record IssueRequest(@NotNull Long userId) {}

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody CreateRequest req) {
        return view(service.create(req.name(), req.totalQuantity()));
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return service.list().stream().map(this::view).toList();
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable Long id) {
        return view(service.get(id));
    }

    @PostMapping("/{id}/issue")
    public void issue(@PathVariable Long id, @Valid @RequestBody IssueRequest req) {
        service.issue(id, req.userId());
    }

    // issuedQuantity(숫자 컬럼)와 issuedRows(실제 발급 행 수)가 다르면 동시성 버그가 난 것이다.
    private Map<String, Object> view(Coupon c) {
        return Map.of(
                "id", c.getId(),
                "name", c.getName(),
                "totalQuantity", c.getTotalQuantity(),
                "issuedQuantity", c.getIssuedQuantity(),
                "remaining", Math.max(0, c.getTotalQuantity() - c.getIssuedQuantity()),
                "issuedRows", service.issuedRows(c.getId()));
    }
}
