package com.quickbite.user.service;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

 

@Service
public class RateLimitService {

	private final StringRedisTemplate redisTemplate;
	
	@Value("${rate-limit.login.max-failed-attempts}")
	private int maxfailedattempts;
	
	@Value("${rate-limit.login.window-minutes}")
	private int windowmin;
	
	@Value("${rate-limit.ip.max-failed-attempts}")
	private int maxfailedipattempts;
	
	@Value("${rate-limit.ip.window-minutes}")
	private int windowipmin;

	public RateLimitService(StringRedisTemplate redisTemplate) {
		super();
		this.redisTemplate = redisTemplate;
	}
	
	
	//emailed based check
	public boolean isloginAllowed(String email) {
		
		//take the failed key
		String key="login-failed:" + email.toLowerCase();
		
		//check count for key
		String count=redisTemplate.opsForValue().get(key);
		
		if(count==null) {
			return true;
		}
		
		return Integer.parseInt(count) < maxfailedattempts;
		
	}
	
	public void failedlogin(String email) {
		
		String key="login-failed:" + email.toLowerCase();
		
		Long count=redisTemplate.opsForValue().increment(key);
		
		if(count!=null && count==1) {
			redisTemplate.expire(key,Duration.ofMinutes(windowmin));
		}
		
	}
	
	public void resetfailedlogin(String email) {
		String key="login-failed:" + email.toLowerCase();
		
		redisTemplate.delete(key);
	}
	
	//check ip based 
	public boolean isiploginAllowed(String ipaddress) {
		
		//take the failed key
		String key="login-ip-failed:" + ipaddress;
		
		//check count for key
		String count=redisTemplate.opsForValue().get(key);
		
		if(count==null) {
			return true;
		}
		
		return Integer.parseInt(count) < maxfailedipattempts;
		
	}
	//check ip based failure
public void failediplogin(String ipaddress) {
		
		String key="login-ip-failed:" + ipaddress;
		
		Long count=redisTemplate.opsForValue().increment(key);
		
		if(count!=null && count==1) {
			redisTemplate.expire(key,Duration.ofMinutes(windowipmin));
		}
		
	}
}
