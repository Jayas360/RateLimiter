package com.limiter.services;

import com.limiter.entity.RateLimitResult;
import com.limiter.utility.RateLimitLuaScript;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RedisRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RedisRateLimiter.class);
    @Autowired
    RedisTemplate<String, Object> redisTemplate;

    @Autowired
    RateLimitLuaScript rateLimitLuaScript;

    private static final String KEY_PREFIX = "rate_limit";
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    public RateLimitResult consume(String userId, String endPoint, int capacity, int refillRate, int refillDurationSeconds) {

        // Redis key
        String key = buildKey(userId, endPoint);

        try{
            List<Long> result = stringRedisTemplate.execute(
                    rateLimitLuaScript.tokenBucketScript(),
                    List.of(key),
                    String.valueOf(capacity),
                    String.valueOf(refillRate),
                    String.valueOf(refillDurationSeconds),
                    String.valueOf(System.currentTimeMillis())
            );

            System.out.println("Inside RateLimit service");


            boolean allowed = result.get(0) == 1L;

            long remaining = result.get(1);
            long retryAfter = result.get(2);
            System.out.println("Allowed:" + allowed + ", remaining:" + remaining + ", retry-after:" + retryAfter);

            log.info("Rate limit check - key: {} , allowed: {}, remaiing: {}", key, allowed, remaining);

            return RateLimitResult.builder()
                    .allowed(allowed)
                    .remainingTokens(remaining)
                    .retryAfterMs(retryAfter)
                    .capacity(capacity)
                    .bucketKey(key)
                    .build();
        } catch (Exception e) {
            // Fail open - if redis  is down, allow the request
            // Change to fail closed (return false) if stricter control needed
            System.out.println("Unable to establish redis connectiion!");
            log.warn("Error in execution for key {}", key, e);

            return RateLimitResult.builder()
                    .allowed(true)
                    .remainingTokens(capacity)
                    .capacity(capacity)
                    .build();
        }
    }

    private String buildKey(String userId, String endPoint) {
        return KEY_PREFIX + ":" + userId + ":" + endPoint;
    }
}

