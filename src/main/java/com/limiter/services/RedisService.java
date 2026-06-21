package com.limiter.services;

import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisService {

    private final RedisTemplate<String, Object> redisTemplate;
    public RedisService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // Set a value
    public void setValue(String key, Object value) {
        System.out.println("Saving key in redis: " + key);
        redisTemplate.opsForValue().set(key, value);
    }

    // get a value
    public Object getValue(String key) {
        System.out.println("Getting value from redis: " + key);
        return redisTemplate.opsForValue().get(key);
    }

    // remove a key
    public void removeKey(String key) {
        redisTemplate.delete(key);
    }

    // check if key exists
    public boolean ifExists(String key) {
        System.out.println("Checking if key exists: " + key);
        return redisTemplate.hasKey(key);
    }

    // Hash operations
    public void saveHash(String key, String field, Object value) {
        redisTemplate.opsForHash().put(key, field,  value);
    }

    public Object getHash(String key, String field) {
        return redisTemplate.opsForHash().get(key, field);
    }

}
