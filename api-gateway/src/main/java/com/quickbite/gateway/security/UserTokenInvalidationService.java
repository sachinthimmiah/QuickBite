package com.quickbite.gateway.security;

import java.time.Instant;

import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
 
import org.springframework.stereotype.Service;

import reactor.core.publisher.Mono;

@Service
public class UserTokenInvalidationService {

    private final ReactiveStringRedisTemplate redisTemplate;

    public UserTokenInvalidationService(ReactiveStringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    //return string value but converted to instant using parse
    public Mono<Instant> getInvalidAfter(String email) {

        return redisTemplate.opsForValue().get(
                "user-token-invalid-after:" + email.toLowerCase()).map(Instant::parse).defaultIfEmpty(Instant.EPOCH);
       

       
    }
}