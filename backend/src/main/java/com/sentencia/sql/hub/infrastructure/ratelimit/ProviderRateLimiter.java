package com.sentencia.sql.hub.infrastructure.ratelimit;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class ProviderRateLimiter {

    private final StringRedisTemplate redis;

    public ProviderRateLimiter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public boolean tryAcquire(String provider, int maxPerWindow, Duration window) {
        String key = "vyraid:ratelimit:" + provider;
        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redis.expire(key, window);
        }
        return count != null && count <= maxPerWindow;
    }
}
