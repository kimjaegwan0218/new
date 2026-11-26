package com.example.coupon;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AuthController {

    private final MemberRepository members;
    private final IssuedCouponRepository issued;
    private final CouponRepository coupons;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final String adminEmail;

    public AuthController(MemberRepository members, IssuedCouponRepository issued, CouponRepository coupons,
            PasswordEncoder encoder, JwtService jwt, @Value("${app.admin-email:admin@example.com}") String adminEmail) {
        this.members = members;
        this.issued = issued;
        this.coupons = coupons;
        this.encoder = encoder;
        this.jwt = jwt;
        this.adminEmail = adminEmail;
    }

    record AuthRequest(@NotBlank @Email String email, @NotBlank @Size(min = 8, max = 72) String password) {}

    @PostMapping("/api/auth/signup")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> signup(@Valid @RequestBody AuthRequest req) {
        String email = req.email().trim().toLowerCase();
        if (members.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 가입된 이메일이에요");
        }
        Member.Role role = email.equalsIgnoreCase(adminEmail) ? Member.Role.ADMIN : Member.Role.USER;
        return tokenFor(members.save(new Member(email, encoder.encode(req.password()), role)));
    }

    @PostMapping("/api/auth/login")
    public Map<String, Object> login(@Valid @RequestBody AuthRequest req) {
        Member member = members.findByEmail(req.email().trim().toLowerCase())
                .filter(m -> encoder.matches(req.password(), m.getPassword()))
                // 이메일이 없는지 비밀번호가 틀렸는지 알려주지 않는다 (가입 여부 노출 방지)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 틀렸어요"));
        return tokenFor(member);
    }

    @GetMapping("/api/me")
    public Map<String, Object> me(@AuthenticationPrincipal Long memberId) {
        Member m = members.findById(memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "다시 로그인하세요"));
        return Map.of("id", m.getId(), "email", m.getEmail(), "role", m.getRole().name());
    }

    @GetMapping("/api/me/coupons")
    public List<Map<String, Object>> myCoupons(@AuthenticationPrincipal Long memberId) {
        return issued.findByUserIdOrderByIdDesc(memberId).stream()
                .map(i -> Map.<String, Object>of(
                        "couponId", i.getCouponId(),
                        "name", coupons.findById(i.getCouponId()).map(Coupon::getName).orElse("(삭제된 쿠폰)"),
                        "issuedAt", i.getIssuedAt().toString()))
                .toList();
    }

    private Map<String, Object> tokenFor(Member m) {
        return Map.of("token", jwt.create(m), "email", m.getEmail(), "role", m.getRole().name());
    }
}
