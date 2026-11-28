package com.quickbite.user.security;

import java.time.Duration;

import java.time.Instant;
 

import org.springframework.data.redis.core.StringRedisTemplate;
 
import org.springframework.stereotype.Service;

@Service
public class TokenBlacklistService {

	
 
	private final JwtService jwtService;
	private final StringRedisTemplate redisTemplate;
	
	
	public TokenBlacklistService(JwtService jwtService,StringRedisTemplate redisTemplate) {
		super();
		this.jwtService = jwtService;
		this.redisTemplate=redisTemplate;
	}

 
 
	//if it is blacklisted add to blacklist
	public void blacklisttoken(String token) {
		Instant expiry=jwtService.getTokenExpiration(token);
		 
		
		
		 if (expiry.isAfter(Instant.now())) {
	           long remainingsec=Duration.between(Instant.now(), expiry).getSeconds();
	           
	        
		 
		 if(remainingsec>0) {
			 redisTemplate.opsForValue().set("blacklist:" + token,"true",Duration.ofSeconds(remainingsec));
		 }
		 }
	}
	
	//checks the token is blacklisted?
	public boolean istokenblacklisted(String token) {
		
		 

	        return Boolean.TRUE.equals(redisTemplate.hasKey("blacklist:" + token));
	}
}
