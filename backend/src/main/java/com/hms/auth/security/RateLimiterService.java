package com.hms.auth.security;

import com.hms.shared.exception.HmsException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final StringRedisTemplate redisTemplate;

    public static class RateLimitExceededException extends HmsException {
        public RateLimitExceededException(String fallback) {
            super(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "error.too_many_requests", fallback);
        }
    }

    public void checkLimit(String bucketKey, int maxRequests, Duration window) {
        try {
            String key = "hms:rl:" + bucketKey;
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, window);
            }
            if (count != null && count > maxRequests) {
                throw new RateLimitExceededException("Too many requests. Please try again later.");
            }
        } catch (RateLimitExceededException ex) {
            throw ex;
        } catch (Exception ex) {
            // Fail open on transient Redis outage so clinic operations don't halt completely,
            // while logging an alert for monitoring.
            log.warn("Redis rate limiter unavailable for key {}: {}", bucketKey, ex.getMessage());
        }
    }
}
