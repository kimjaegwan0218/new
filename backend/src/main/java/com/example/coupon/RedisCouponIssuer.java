package com.example.coupon;

import java.util.List;
import java.util.concurrent.TimeUnit;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

// Redis를 쓰는 두 전략. 여기에는 @Transactional을 붙이지 않는다:
// DB 트랜잭션(CouponService)이 커밋된 뒤에 락을 풀어야 다음 요청이 바뀐 값을 본다.
@Component
public class RedisCouponIssuer {

    // 중복 확인 → 재고 확인 → 재고 -1, 사용자 등록을 Redis 안에서 한 번에 실행한다 (중간에 다른 요청이 끼어들 수 없음).
    private static final DefaultRedisScript<Long> TAKE = new DefaultRedisScript<>("""
            local stock = redis.call('GET', KEYS[1])
            if not stock then return 3 end
            if redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1 then return 1 end
            if tonumber(stock) <= 0 then return 2 end
            redis.call('DECR', KEYS[1])
            redis.call('SADD', KEYS[2], ARGV[1])
            return 0
            """, Long.class);

    private final CouponService service;
    private final StringRedisTemplate redis;
    private final RedissonClient redisson;
    private final String prefix;

    public RedisCouponIssuer(CouponService service, StringRedisTemplate redis, RedissonClient redisson,
            @Value("${coupon.redis-prefix:coupon:}") String prefix) {
        this.service = service;
        this.redis = redis;
        this.redisson = redisson;
        this.prefix = prefix;
    }

    // 쿠폰을 만들 때 Redis 재고를 채우고 이전 발급자 목록을 비운다.
    public void initStock(Coupon coupon) {
        redis.delete(usersKey(coupon.getId()));
        redis.opsForValue().set(stockKey(coupon.getId()), String.valueOf(coupon.getTotalQuantity()));
    }

    // 전략 redis-lock: 쿠폰마다 Redisson 락 하나. 락을 잡은 요청만 기존 발급 로직을 실행한다.
    public void issueWithLock(Long couponId, Long userId) {
        RLock lock = redisson.getLock(prefix + couponId + ":lock");
        boolean locked;
        try {
            // 최대 30초 줄 서기. 만료 시간을 주지 않으면 Redisson이 락을 쥔 동안 계속 연장하고(watchdog),
            // 서버가 죽으면 30초 뒤 풀린다. 고정 만료(예: 3초)는 커밋 전에 락이 풀려 초과 발급될 수 있다.
            locked = lock.tryLock(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw busy();
        }
        if (!locked) {
            throw busy();
        }
        try {
            service.issue(couponId, userId);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    // 전략 redis-atomic: 락 없이 Lua 스크립트 한 번으로 판정하고, 통과한 요청만 DB에 기록한다.
    public void issueAtomic(Long couponId, Long userId) {
        // DB는 재고 키가 없을 때만 읽는다. 소진·중복으로 거절되는 대부분의 요청이 DB 커넥션을 쓰지 않게 하려고.
        // (모니터링에서 redis-atomic인데도 DB 커넥션 대기가 190개까지 쌓이는 것을 보고 고친 부분)
        Long r = take(couponId, userId);
        if (r == 3) {
            Coupon coupon = service.get(couponId); // 없는 쿠폰이면 여기서 404
            // 재고 키가 없다 (쿠폰을 만들 때 Redis가 꺼져 있었거나 Redis 데이터가 날아감). DB 기준으로 한 번 채운다.
            // 누가 먼저 채웠으면 그 값을 쓴다. 숫자가 조금 낡아도 DB의 수량 조건(increaseIssued)이 초과 발급을 막는다.
            redis.opsForValue().setIfAbsent(stockKey(couponId),
                    String.valueOf(Math.max(0, coupon.getTotalQuantity() - coupon.getIssuedQuantity())));
            r = take(couponId, userId);
            if (r == 3) {
                throw busy(); // 채운 직후 또 사라졌다: 그냥 통과시키면 Redis 재고 차감 없이 기록된다
            }
        }
        if (r == 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 받은 쿠폰이에요");
        }
        if (r == 2) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "쿠폰이 모두 소진됐어요");
        }
        boolean recorded;
        try {
            recorded = service.record(couponId, userId);
        } catch (RuntimeException e) {
            // DB 저장이 실패하면 Redis에서 가져간 재고를 돌려놓는다. 안 그러면 쿠폰이 허공으로 사라진다.
            redis.opsForValue().increment(stockKey(couponId));
            redis.opsForSet().remove(usersKey(couponId), String.valueOf(userId));
            throw e;
        }
        if (!recorded) {
            // Redis 재고가 실제보다 많았다. 돌려놓지 않고 0으로 맞춰, 다음 요청부터는 DB까지 오지 않게 한다.
            redis.opsForValue().set(stockKey(couponId), "0");
            redis.opsForSet().remove(usersKey(couponId), String.valueOf(userId));
            throw new ResponseStatusException(HttpStatus.CONFLICT, "쿠폰이 모두 소진됐어요");
        }
    }

    private Long take(Long couponId, Long userId) {
        return redis.execute(TAKE, List.of(stockKey(couponId), usersKey(couponId)), String.valueOf(userId));
    }

    private String stockKey(Long couponId) {
        return prefix + couponId + ":stock";
    }

    private String usersKey(Long couponId) {
        return prefix + couponId + ":users";
    }

    private ResponseStatusException busy() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "요청이 몰려 있어요. 잠시 후 다시 시도하세요");
    }
}
