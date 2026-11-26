package com.example.coupon;

import java.util.Map;
import javax.sql.DataSource;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// 뼈대 확인용: 백엔드가 MySQL, Redis와 연결되는지 보여준다.
@RestController
public class HealthController {

    private final DataSource dataSource;
    private final RedisConnectionFactory redis;

    public HealthController(DataSource dataSource, RedisConnectionFactory redis) {
        this.dataSource = dataSource;
        this.redis = redis;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of(
                "backend", "UP",
                "mysql", check(() -> dataSource.getConnection().close()),
                "redis", check(() -> redis.getConnection().ping()));
    }

    private String check(ThrowingRunnable r) {
        try {
            r.run();
            return "UP";
        } catch (Exception e) {
            return "DOWN";
        }
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
