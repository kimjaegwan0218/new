package com.example.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class CouponServiceTest {

    @Autowired
    CouponService service;

    @Test
    void 한명씩_요청하면_정확히_수량만큼_발급된다() {
        Coupon coupon = service.create("순차", 3);
        service.issue(coupon.getId(), 1L);
        assertThatThrownBy(() -> service.issue(coupon.getId(), 1L))
                .hasMessageContaining("이미 받은");
        service.issue(coupon.getId(), 2L);
        service.issue(coupon.getId(), 3L);
        assertThatThrownBy(() -> service.issue(coupon.getId(), 4L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("소진");
        assertThat(service.issuedRows(coupon.getId())).isEqualTo(3);
    }

    // 로드맵 2단계: 락이 없어서 동시 요청 시 100장보다 많이 나간다. 3단계에서 동시성 제어를 넣으면 isEqualTo(100)으로 바꾼다.
    @Test
    void 동시에_1000명이_요청하면_100장보다_많이_발급된다_버그재현() throws Exception {
        Coupon coupon = service.create("선착순", 100);
        int requests = 1000;
        ExecutorService pool = Executors.newFixedThreadPool(32);
        CountDownLatch done = new CountDownLatch(requests);
        for (long u = 1; u <= requests; u++) {
            long userId = u;
            pool.submit(() -> {
                try {
                    service.issue(coupon.getId(), userId);
                } catch (Exception ignored) {
                    // 소진 응답은 정상
                } finally {
                    done.countDown();
                }
            });
        }
        done.await();
        pool.shutdown();

        long issued = service.issuedRows(coupon.getId());
        int counter = service.get(coupon.getId()).getIssuedQuantity();
        System.out.println("쿠폰 100장에 1000명 동시 요청 → 발급 행 " + issued + "건, issuedQuantity 숫자 " + counter);
        assertThat(issued).isGreaterThan(100);
    }
}
