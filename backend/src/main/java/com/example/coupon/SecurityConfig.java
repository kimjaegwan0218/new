package com.example.coupon;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtService jwt,
            @Value("${management.server.port:8081}") int managementPort) throws Exception {
        return http
                // 쿠키 세션이 아니라 Authorization 헤더 토큰을 쓰므로 CSRF 공격 대상이 아니다.
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/health", "/api/auth/**", "/error").permitAll()
                        // 관리 포트(지표)는 밖으로 열지 않는 포트라 로그인 없이 Prometheus가 읽게 한다
                        .requestMatchers(req -> req.getLocalPort() == managementPort).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/shows/*/queue").authenticated() // 내 순번은 로그인해야 안다
                        .requestMatchers(HttpMethod.GET, "/api/coupons/**", "/api/shows/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/coupons", "/api/shows").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new JwtFilter(jwt), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // "Authorization: Bearer 토큰"이 올바르면 로그인한 회원으로 표시한다. principal은 회원 id(Long).
    static class JwtFilter extends OncePerRequestFilter {

        private final JwtService jwt;

        JwtFilter(JwtService jwt) {
            this.jwt = jwt;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            String header = req.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ")) {
                try {
                    Claims claims = jwt.parse(header.substring(7));
                    var auth = new UsernamePasswordAuthenticationToken(
                            Long.valueOf(claims.getSubject()), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + claims.get("role", String.class))));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                } catch (JwtException | IllegalArgumentException e) {
                    // 잘못되거나 만료된 토큰: 로그인 안 한 것으로 취급 → 보호된 API는 401
                }
            }
            chain.doFilter(req, res);
        }
    }
}
