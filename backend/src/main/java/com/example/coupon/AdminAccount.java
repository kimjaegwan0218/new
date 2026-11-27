package com.example.coupon;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// 관리자 계정은 회원가입으로 만들 수 없다 (이메일 확인이 없어 아무나 먼저 가입하면 관리자가 되기 때문).
// 서버가 켜질 때 환경변수 ADMIN_EMAIL / ADMIN_PASSWORD로 한 번만 만든다.
@Component
class AdminAccount implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminAccount.class);

    private final MemberRepository members;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    AdminAccount(MemberRepository members, PasswordEncoder encoder,
            @Value("${app.admin-email}") String email, @Value("${app.admin-password:}") String password) {
        this.members = members;
        this.encoder = encoder;
        this.email = email.trim().toLowerCase();
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (members.existsByEmail(email)) {
            // 이미 있는 계정은 건드리지 않는다. 일반 회원이 먼저 가입한 이메일이면 관리자로 올리지 않는다.
            return;
        }
        if (password.length() < 8) {
            log.warn("관리자 계정이 없어요. ADMIN_PASSWORD(8자 이상) 환경변수를 설정하고 다시 시작하면 {} 계정이 생겨요", email);
            return;
        }
        members.save(new Member(email, encoder.encode(password), Member.Role.ADMIN));
        log.info("관리자 계정 {} 을 만들었어요", email);
    }
}
