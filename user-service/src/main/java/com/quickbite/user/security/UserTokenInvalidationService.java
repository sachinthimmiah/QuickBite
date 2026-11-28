 
package com.quickbite.user.security;

import java.time.Instant;
import java.time.Duration;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class UserTokenInvalidationService {

    private final StringRedisTemplate redisTemplate;

    public UserTokenInvalidationService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void invalidateUserTokens(String email) {
        redisTemplate.opsForValue().set(
                "user-token-invalid-after:" + email.toLowerCase(),
                Instant.now().toString(),
                Duration.ofMinutes(20)
        );
    }

    public Instant getInvalidAfter(String email) {
        String timestamp = redisTemplate.opsForValue().get(
                "user-token-invalid-after:" + email.toLowerCase()
        );

        if (timestamp == null) {
            return Instant.EPOCH;
        }

        return Instant.parse(timestamp);
    }
}
