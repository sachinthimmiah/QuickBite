package com.quickbite.gateway.security;

import java.time.Instant;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtService {

	private final SecretKey secretKey;

	 
	
	public JwtService(@Value("${spring.security.jwt.secret}") String secret) {

		byte[] keyBytes=Decoders.BASE64.decode(secret);
		
		this.secretKey=Keys.hmacShaKeyFor(keyBytes);
		
	}
	
	public boolean validateToken(String token) {
		
		try {
			
			Jwts.parser().verifyWith(secretKey).build().parseSignedClaims(token);
			
			return true;
		}catch (JwtException | IllegalArgumentException  e) {
			 return false;
		}
	}
	
	public String extractEmail(String token) {

	    return Jwts.parser()
	            .verifyWith(secretKey)
	            .build()
	            .parseSignedClaims(token)
	            .getPayload()
	            .getSubject();
	}

	public Instant getTokenIssuedAt(String token) {

	    return Jwts.parser()
	            .verifyWith(secretKey)
	            .build()
	            .parseSignedClaims(token)
	            .getPayload()
	            .getIssuedAt()
	            .toInstant();
	}
	
}
