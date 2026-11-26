package com.example.coupon;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {

    private final PaymentService service;
    private final String clientKey;

    public PaymentController(PaymentService service, @Value("${app.toss.client-key}") String clientKey) {
        this.service = service;
        this.clientKey = clientKey;
    }

    record OrderRequest(@NotNull Long showId, @NotEmpty @Size(max = ShowService.MAX_SEATS_PER_MEMBER) List<Long> seatIds) {}

    record ConfirmRequest(@NotBlank String paymentKey, @NotBlank String orderId, long amount) {}

    // 결제창을 열기 위한 정보. clientKey는 브라우저에 공개돼도 되는 키다 (시크릿 키는 절대 아님).
    @PostMapping("/api/payments/orders")
    public Map<String, Object> order(@Valid @RequestBody OrderRequest req, @AuthenticationPrincipal Long memberId) {
        Map<String, Object> res = new HashMap<>(service.view(service.createOrder(req.showId(), req.seatIds(), memberId)));
        res.put("clientKey", clientKey);
        res.put("customerKey", UUID.randomUUID().toString()); // 추측할 수 없는 값이어야 해서 회원 id나 이메일을 쓰지 않는다
        return res;
    }

    @PostMapping("/api/payments/confirm")
    public Map<String, Object> confirm(@Valid @RequestBody ConfirmRequest req, @AuthenticationPrincipal Long memberId) {
        return service.view(service.confirm(req.paymentKey(), req.orderId(), req.amount(), memberId));
    }
}
