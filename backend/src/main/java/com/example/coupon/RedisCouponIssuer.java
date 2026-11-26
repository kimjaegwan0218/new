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
            if redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1 then return 1 end
            if tonumber(redis.call('GET', KEYS[1]) or '0') <= 0 then return 2 end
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
            // 최대 30초 줄 서기. 락은 3초 뒤 자동으로 풀린다(락 잡은 서버가 죽어도 영원히 막히지 않게).
            locked = lock.tryLock(30, 3, TimeUnit.SECONDS);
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
        service.get(couponId); // 없는 쿠폰이면 404
        Long r = redis.execute(TAKE, List.of(stockKey(couponId), usersKey(couponId)), String.valueOf(userId));
        if (r == 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 받은 쿠폰이에요");
        }
        if (r == 2) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "쿠폰이 모두 소진됐어요");
        }
        try {
            service.record(couponId, userId);
        } catch (RuntimeException e) {
            // DB 저장이 실패하면 Redis에서 가져간 재고를 돌려놓는다. 안 그러면 쿠폰이 허공으로 사라진다.
            redis.opsForValue().increment(stockKey(couponId));
            redis.opsForSet().remove(usersKey(couponId), String.valueOf(userId));
            throw e;
        }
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
