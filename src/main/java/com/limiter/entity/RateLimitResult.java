package com.limiter.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RateLimitResult {
    private boolean allowed;
    private long remainingTokens;
    private long retryAfterMs;
    private int capacity;
    private String bucketKey;

}
