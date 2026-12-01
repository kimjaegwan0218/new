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

    @Autowired
    org.springframework.data.redis.core.StringRedisTemplate redis;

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

    // Redis가 예전 스냅샷으로 돌아가 재고가 실제보다 많아져도 DB가 수량을 지킨다.
    @Test
    void Redis_재고가_실제보다_많아도_수량을_넘지_않는다() {
        Coupon coupon = newCoupon(2);
        issue(coupon, 1L, "redis-atomic");
        issue(coupon, 2L, "redis-atomic");
        redis.opsForValue().set("test:coupon:" + coupon.getId() + ":stock", "5");
        assertThatThrownBy(() -> issue(coupon, 3L, "redis-atomic")).hasMessageContaining("소진");
        assertThat(service.issuedRows(coupon.getId())).isEqualTo(2);
        assertThat(redis.opsForValue().get("test:coupon:" + coupon.getId() + ":stock")).isEqualTo("0"); // 다음 요청은 Redis에서 끝난다
    }

    // 쿠폰을 만들 때 Redis가 꺼져 있었거나 재고 키가 사라져도 DB 기준으로 다시 채워 발급한다.
    @Test
    void Redis_재고_키가_없으면_DB_기준으로_채운다() {
        Coupon coupon = service.create("재고 키 없음", 2); // initStock을 부르지 않는다
        redis.delete(java.util.List.of("test:coupon:" + coupon.getId() + ":stock", "test:coupon:" + coupon.getId() + ":users"));
        issue(coupon, 1L, "redis-atomic");
        issue(coupon, 2L, "redis-atomic");
        assertThatThrownBy(() -> issue(coupon, 3L, "redis-atomic")).hasMessageContaining("소진");
        assertThat(service.issuedRows(coupon.getId())).isEqualTo(2);
    }

    private Coupon newCoupon(int quantity) {
        Coupon coupon = service.create("테스트", quantity);
        redisIssuer.initStock(coupon);
        return coupon;
    }

    private void issue(Coupon coupon, long userId, String strategy) {
        controller.issue(coupon.getId(), strategy, userId); // 로그인 회원 id 자리에 userId를 넣는다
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

    // redis-atomic은 Redis 재고 키가 없을 때만 DB를 읽는다. 없는 쿠폰은 그때 404가 나야 한다.
    @Test
    void 없는_쿠폰을_redis_atomic으로_요청하면_404() {
        assertThatThrownBy(() -> redisIssuer.issueAtomic(999_999L, 1L)).hasMessageContaining("쿠폰이 없어요");
    }
}
