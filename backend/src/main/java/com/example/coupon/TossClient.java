package com.example.coupon;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

// 토스페이먼츠 서버 API. 시크릿 키는 서버에만 있고, 로그나 응답에 절대 내보내지 않는다.
@Component
public class TossClient {

    // 토스가 거절했을 때의 오류 코드·메시지 (예: REJECT_CARD_COMPANY)
    public static class TossException extends RuntimeException {
        final String code;

        TossException(String code, String message) {
            super(message);
            this.code = code;
        }
    }

    private final RestClient http;

    public TossClient(@Value("${app.toss.secret-key}") String secretKey) {
        String auth = Base64.getEncoder().encodeToString((secretKey + ":").getBytes(StandardCharsets.UTF_8));
        // 기본값은 시간 제한이 없어, 토스가 응답 없이 멈추면 요청 스레드가 끝없이 기다린다.
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.http = RestClient.builder()
                .requestFactory(factory)
                .baseUrl("https://api.tosspayments.com")
                .defaultHeader("Authorization", "Basic " + auth)
                .build();
    }

    // 결제 승인. 결제창 인증 후 10분 안에 불러야 한다.
    public void confirm(String paymentKey, String orderId, long amount) {
        post("/v1/payments/confirm", Map.of("paymentKey", paymentKey, "orderId", orderId, "amount", amount));
    }

    // 승인된 결제를 전액 취소(환불)한다.
    public void cancel(String paymentKey, String reason) {
        post("/v1/payments/" + paymentKey + "/cancel", Map.of("cancelReason", reason));
    }

    private void post(String path, Map<String, Object> body) {
        try {
            http.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            Map<?, ?> error = e.getResponseBodyAs(Map.class);
            throw new TossException(
                    error == null ? "TOSS_ERROR" : String.valueOf(error.get("code")),
                    error == null ? "토스 결제 서버 오류" : String.valueOf(error.get("message")));
        }
    }
}
