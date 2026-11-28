package com.quickbite.gateway.security;

import org.springframework.data.redis.core.ReactiveStringRedisTemplate;


import org.springframework.stereotype.Service;

import reactor.core.publisher.Mono;

@Service
public class TokenBlacklistService {

	//StringRedisTemplate is synchronous(blocking)
	//ReactiveStringRedisTemplate is asynchronous (non -blocking)
	
	//return Boolean.TRUE.equals(redisTemplate.hasKey("blacklist:" + token));  -> blocking
	private final ReactiveStringRedisTemplate redisTemplate;

	public TokenBlacklistService(ReactiveStringRedisTemplate redisTemplate) {
		super();
		this.redisTemplate = redisTemplate;
	}
	
	public Mono<Boolean> isTokenBlacklisted(String token) {
		return redisTemplate.hasKey("blacklist:" + token);
	}
}
