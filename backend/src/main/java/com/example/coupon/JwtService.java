package com.example.coupon;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// 토큰 안에 회원 id(subject)와 역할(role)을 넣고 비밀키로 서명한다. 서버는 서명만 확인하면 되므로 세션 저장소가 필요 없다.
// shortcut: 리프레시 토큰이 없어 1시간 뒤엔 다시 로그인해야 한다. 오래 머무는 서비스가 되면 리프레시 토큰을 추가.
@Component
public class JwtService {

    private static final Duration EXPIRY = Duration.ofHours(1);

    private final SecretKey key;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("환경변수 JWT_SECRET에 32자 이상의 비밀값을 넣어 주세요");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String create(Member member) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(member.getId()))
                .claim("role", member.getRole().name())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + EXPIRY.toMillis()))
                .signWith(key)
                .compact();
    }

    // 서명이 틀리거나 만료되면 예외가 난다.
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
