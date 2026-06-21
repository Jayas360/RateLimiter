package com.limiter.utility;

import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@SuppressWarnings("unchecked")
@Component
public class RateLimitLuaScript {

    public RedisScript<List<Long>> tokenBucketScript() {
        String script = """
                local key = KEYS[1]
                local capacity = tonumber(ARGV[1])
                local refill_rate = tonumber(ARGV[2])
                local refill_duration_ms = tonumber(ARGV[3]) * 1000
                local now = tonumber(ARGV[4])
                
                -- Get existing bucket
                local bucket = redis.call('HMGET', key, 'tokens', 'last_refill')
                local tokens = tonumber(bucket[1])
                local last_refill = tonumber(bucket[2])
                
                -- Initialize bucket if it does not exist
                if tokens == nil then
                    tokens = capacity
                    last_refill = now
                end
                
                -- calculate tokens to add based on elapsed time
                local elapsed = now - last_refill
                
                local tokens_to_add = math.floor( ( elapsed / refill_duration_ms ) * refill_rate )
                
                tokens = tokens + tokens_to_add
                
                -- Refill tokens max up to capacity
                if tokens > capacity then
                    tokens = capacity
                end
                
                last_refill = now
                
                -- check if request is allowed
                local allowed = 0
                local retry_after = 0
                
                if tokens > 0 then
                    allowed = 1
                    tokens = tokens - 1
                else
                    -- calculate when next token will be available
                    local ms_per_token = refill_duration_ms / refill_rate
                    retry_after = math.ceil(ms_per_token - elapsed % ms_per_token)
                end
                
                -- save bucket state with TTL
                redis.call('HMSET', key, 'tokens', tokens, 'last_refill', last_refill)
                redis.call('PEXPIRE', key, refill_duration_ms * 10)
                
                return {allowed, tokens, retry_after}
                """;

        DefaultRedisScript<List<Long>> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(script);
        redisScript.setResultType((Class<List<Long>>) (Class<?>) List.class);
        return redisScript;

    }

}
