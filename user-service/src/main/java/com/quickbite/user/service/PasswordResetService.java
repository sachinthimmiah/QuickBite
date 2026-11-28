package com.quickbite.user.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.quickbite.user.security.PasswordResetToken;

import tools.jackson.databind.ObjectMapper;

@Service
public class PasswordResetService {

	
	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectmapper;
	
	
	public PasswordResetService(StringRedisTemplate redisTemplate, ObjectMapper objectmapper) {
		super();
		this.redisTemplate = redisTemplate;
		this.objectmapper = objectmapper;
	}

	private final SecureRandom random=new SecureRandom();
	
	public String createresetToken(String email) {
		
		byte[] randombyte=new byte[32];  //random 32 byte
		
		random.nextBytes(randombyte);
		
		String token=Base64.getUrlEncoder().withoutPadding().encodeToString(randombyte); //convert to string
		
		Instant expirytime=Instant.now().plusSeconds(900);  //current time with expiry time
		
		PasswordResetToken resettoken=new PasswordResetToken(email, token, expirytime);
		
		try {
			//convert to json from object
			String json=objectmapper.writeValueAsString(resettoken);
			
			//store as key -> pass-reset and json contains email token and expirytime and 3 argument is time in 15minutes
			redisTemplate.opsForValue().set("pass-reset:" + token, json,java.time.Duration.ofMinutes(15));
			
			 
			
		}catch (Exception e) {
			 throw new RuntimeException("Could not store password reset token", e);
		}
		
	 
		
		return token;
	}
	
	public PasswordResetToken ValidatresetToken(String token) {
 
		if(token==null || token.isBlank()) {
			return null;
		}
		
		String json=redisTemplate.opsForValue().get("pass-reset:" + token);
		
		
		System.out.println("Reset token received: " + token);
		System.out.println("Redis data found: " + (json != null));
		 
		if(json==null) {
			return null;
		 }
		
		try {
			//convert json to object 
			PasswordResetToken resetToken=objectmapper.readValue(json,PasswordResetToken.class);
			
			if(Instant.now().isAfter(resetToken.getExpirytime())) {
				removeResetToken(token);
				return null;
			}
			
			return resetToken;
		}catch (Exception e) {
			throw new RuntimeException("Could not read password reset token", e);
		}
		
	}
	
	//to remove the token from redis
	  public void removeResetToken(String token) {
	         if(token!=null && !token.isBlank()) {
	        	 redisTemplate.delete("pass-reset:" + token);
	         }
	    }
	  
	  public String consumeResetToken(String token) {
		    if (token == null || token.isBlank()) {
		        return null;
		    }

		    return redisTemplate.opsForValue()
		            .getAndDelete("pass-reset:" + token);
		}
	  
	  public PasswordResetToken convertToResetToken(String json) {
		    if (json == null || json.isBlank()) {
		        return null;
		    }

		    try {
		        return objectmapper.readValue(json, PasswordResetToken.class);
		    } catch (Exception e) {
		        throw new RuntimeException("Could not read password reset token", e);
		    }
		}
	
}
