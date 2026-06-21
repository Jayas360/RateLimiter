package com.limiter.aspects;

import com.limiter.custom_annotations.RateLimited;
import com.limiter.entity.RateLimitResult;
import com.limiter.exception.RateLimitExceededException;
import com.limiter.services.RateLimiter;
import com.limiter.services.RedisRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Aspect
@Component
public class RedisRateLimitAspect {

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    RedisRateLimiter redisRateLimiter;

    @Autowired
    HttpServletRequest request;

    @Autowired
    HttpServletResponse response;

    // Intercept any method annotated with RateLimited
    @Around("@annotation(rateLimited)")
    public Object handleRateLimit(ProceedingJoinPoint joinPoint, RateLimited
                                   rateLimited) throws Throwable {

        System.out.println("Inside Redis RateLimit aspect");
        // Identify client
        String clientId = resolveClientId(rateLimited);

        //Resolve endpoint name
        String endPoint = resolveEndpoint(joinPoint, rateLimited);


        // Check rate limit via redis
        RateLimitResult result = redisRateLimiter.consume(
                clientId,
                endPoint,
                10,
                rateLimited.requests(),
                rateLimited.seconds()
        );

        // Always add rate limit headers
        addRateLimitHeaders(result);

        // Allow or reject
        if(!result.isAllowed()) {
            log.warn("Rate limit exceeded - client: {}, endpoint: {}", clientId, endPoint);
            return writeRateLimitExceededResponse(response, result);
        }

        return joinPoint.proceed();
    }

    private Object writeRateLimitExceededResponse(HttpServletResponse response, RateLimitResult result)
            throws IOException {

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value()); // 429
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Retry-After", String.valueOf(result.getRetryAfterMs() / 1000)); // seconds
        response.setHeader("X-RateLimit-Remaining", "0");
        response.setHeader("X-RateLimit-Capacity", String.valueOf(result.getCapacity()));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Too Many Requests");
        body.put("message", "Rate limit exceeded. Please try again later.");
        body.put("retryAfterMs", result.getRetryAfterMs());
        body.put("capacity", result.getCapacity());

        response.getWriter().write(objectMapper.writeValueAsString(body));
        response.getWriter().flush();

        // Mark the response as already committed so Spring MVC doesn't try to write its own
        return null;
    }

    // Add standard rate limit headers
    private void addRateLimitHeaders(RateLimitResult result) {
        response.setHeader("X-RateLimit-limit", String.valueOf(result.getCapacity()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.getRemainingTokens()));
        if(!result.isAllowed()) {
            response.setHeader("Retry-After", String.valueOf(result.getRetryAfterMs()
            /1000));
            response.setHeader("X-RateLimit-Retry-After-MS", String.valueOf(result.getRetryAfterMs()));
        }
    }

    // Resolve endpoint name
    private String resolveEndpoint(ProceedingJoinPoint joinPoint, RateLimited rateLimit) {
        if(!rateLimit.bucketName().isEmpty()) {
            return rateLimit.bucketName();
        }

        // Default: classname.methodName
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();

        return className + "." + methodName;
    }

    // Resolve who is making request
    private String resolveClientId(RateLimited rateLimit) {
        return switch (rateLimit.limitBy()) {
            case USER -> getCurrentUserId();
            case IP -> getClientIp();
            case USER_AND_ENDPOINT -> getCurrentUserId();
        };
    }

    // Get client ip (handles proxies)
    private String getClientIp() {
        String ip = request.getHeader("X-Forwarded-For");
        if(ip == null || ip.isBlank()) ip = request.getRemoteAddr();
        return "ip:" + ip.split(",")[0].trim();
    }

    // Get userId from spring security context
    private String getCurrentUserId() {
        String id = String.valueOf(UUID.randomUUID());

        return id;
    }
}
