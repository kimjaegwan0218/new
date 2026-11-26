package com.example.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

// H2 + 실제 Redis(localhost:6379)로 돈다. Redis 키는 test: 접두사로 개발 서버와 분리된다.
@SpringBootTest
class CouponServiceTest {

    @Autowired
    CouponService service;

    @Autowired
    RedisCouponIssuer redisIssuer;

    @Autowired
    CouponController controller; // 전략 선택(switch)을 HTTP와 똑같이 타기 위해

    @ParameterizedTest
    @ValueSource(strings = {"none", "db-lock", "redis-lock", "redis-atomic"})
    void 한명씩_요청하면_정확히_수량만큼_발급된다(String strategy) {
        Coupon coupon = newCoupon(3);
        issue(coupon, 1L, strategy);
        assertThatThrownBy(() -> issue(coupon, 1L, strategy)).hasMessageContaining("이미 받은");
        issue(coupon, 2L, strategy);
        issue(coupon, 3L, strategy);
        assertThatThrownBy(() -> issue(coupon, 4L, strategy))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("소진");
        assertThat(service.issuedRows(coupon.getId())).isEqualTo(3);
        assertThat(service.get(coupon.getId()).getIssuedQuantity()).isEqualTo(3);
    }

    // 2단계 버그 재현: 락이 없으면 100장보다 많이 나간다.
    @Test
    void 락이_없으면_1000명_동시_요청에_100장보다_많이_발급된다() throws Exception {
        Coupon coupon = newCoupon(100);
        long ms = rush(coupon, "none");
        long rows = service.issuedRows(coupon.getId());
        System.out.printf("[none] 발급 행 %d건, issuedQuantity %d, %dms%n",
                rows, service.get(coupon.getId()).getIssuedQuantity(), ms);
        assertThat(rows).isGreaterThan(100);
    }

    @ParameterizedTest
    @ValueSource(strings = {"db-lock", "redis-lock", "redis-atomic"})
    void 동시성_제어를_넣으면_정확히_100장만_발급된다(String strategy) throws Exception {
        long[] times = new long[3];
        for (int run = 0; run < 3; run++) {
            Coupon coupon = newCoupon(100);
            times[run] = rush(coupon, strategy);
            assertThat(service.issuedRows(coupon.getId())).isEqualTo(100);
            assertThat(service.get(coupon.getId()).getIssuedQuantity()).isEqualTo(100);
        }
        java.util.Arrays.sort(times);
        System.out.printf("[%s] 3회 %s ms, 중앙값 %dms%n", strategy, java.util.Arrays.toString(times), times[1]);
    }

    private Coupon newCoupon(int quantity) {
        Coupon coupon = service.create("테스트", quantity);
        redisIssuer.initStock(coupon);
        return coupon;
    }

    private void issue(Coupon coupon, long userId, String strategy) {
        controller.issue(coupon.getId(), new CouponController.IssueRequest(userId), strategy);
    }

    // 서로 다른 사용자 1000명이 32개 스레드로 동시에 요청한다. 걸린 시간(ms)을 돌려준다.
    private long rush(Coupon coupon, String strategy) throws InterruptedException {
        int requests = 1000;
        ExecutorService pool = Executors.newFixedThreadPool(32);
        CountDownLatch done = new CountDownLatch(requests);
        long start = System.nanoTime();
        for (long u = 1; u <= requests; u++) {
            long userId = u;
            pool.submit(() -> {
                try {
                    issue(coupon, userId, strategy);
                } catch (Exception ignored) {
                    // 소진 응답은 정상
                } finally {
                    done.countDown();
                }
            });
        }
        done.await();
        pool.shutdown();
        return (System.nanoTime() - start) / 1_000_000;
    }
}
