package com.limiter.services;

import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final RedisService redisService;

    public UserService(RedisService redisService) {
        this.redisService = redisService;
    }

    public String getUser(String userId) {
        if(redisService.ifExists(userId)) {
            redisService.getValue(userId);
            return "User already cached";
        }
        System.out.println("Cache Miss for: " + userId);
        redisService.setValue(
                userId, null
        );
        return "First time user";
    }
}
