package com.example.coupon;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

// 공연마다 Redis 대기열 하나.
//  - 줄 서기: ZSET queue:{공연}:wait 에 (회원 id, 들어온 시각) 저장 → 시각 순으로 정렬된다.
//  - 입장: 1초마다 앞에서 batch-size명을 꺼내(ZPOPMIN) 입장권 queue:{공연}:pass:{회원} 을 10분짜리로 발급한다.
//  - 좌석 선택·결제는 입장권이 있어야 할 수 있다.
@Service
public class QueueService {

    private static final Duration PASS_TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redis;
    private final ShowRepository shows;
    private final String prefix;
    private final int batchSize;

    public QueueService(StringRedisTemplate redis, ShowRepository shows,
            @Value("${coupon.redis-prefix:coupon:}") String prefix,
            @Value("${app.queue.batch-size:50}") int batchSize) {
        this.redis = redis;
        this.shows = shows;
        this.prefix = prefix;
        this.batchSize = batchSize;
    }

    // 줄 서기. 이미 줄에 있으면 순번이 바뀌지 않는다 (ZADD NX).
    public Map<String, Object> enter(Long showId, Long memberId) {
        if (!hasPass(showId, memberId)) {
            redis.opsForZSet().addIfAbsent(waitKey(showId), String.valueOf(memberId), System.currentTimeMillis());
        }
        return status(showId, memberId);
    }

    public Map<String, Object> status(Long showId, Long memberId) {
        Long ttl = redis.getExpire(passKey(showId, memberId));
        if (ttl != null && ttl > 0) {
            return Map.of("status", "ALLOWED", "passSeconds", ttl);
        }
        Long rank = redis.opsForZSet().rank(waitKey(showId), String.valueOf(memberId));
        if (rank == null) {
            return Map.of("status", "NONE");
        }
        Long total = redis.opsForZSet().zCard(waitKey(showId));
        return Map.of("status", "WAITING", "rank", rank + 1, "total", total);
    }

    public boolean hasPass(Long showId, Long memberId) {
        return Boolean.TRUE.equals(redis.hasKey(passKey(showId, memberId)));
    }

    public void allow(Long showId, Long memberId) {
        redis.opsForValue().set(passKey(showId, memberId), "1", PASS_TTL);
    }

    // shortcut: 서버가 여러 대면 대마다 tick이 돌아 초당 입장 인원이 대수만큼 늘어난다. 여러 대로 늘릴 때 Redisson 락으로 한 대만 돌게 한다.
    @Scheduled(fixedDelayString = "${app.queue.interval-ms:1000}", initialDelayString = "${app.queue.interval-ms:1000}")
    public void tick() {
        for (Show show : shows.findByStartsAtAfter(LocalDateTime.now())) {
            Set<TypedTuple<String>> next = redis.opsForZSet().popMin(waitKey(show.getId()), batchSize);
            if (next != null) {
                next.forEach(t -> allow(show.getId(), Long.valueOf(t.getValue())));
            }
        }
    }

    private String waitKey(Long showId) {
        return prefix + "queue:" + showId + ":wait";
    }

    private String passKey(Long showId, Long memberId) {
        return prefix + "queue:" + showId + ":pass:" + memberId;
    }
}
