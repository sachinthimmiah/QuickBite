package com.quickbite.user.security;

import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

	private final SecretKey secretKey;
	private final long expirytime; // 15 min
	
	public JwtService(@Value("${jwt.secret}") String secret,
			@Value("${jwt.expiration-ms}") long expirationTime) {
		
		byte[] keybytes=Decoders.BASE64.decode(secret);  //convert base 64 to bytes
		
		this.secretKey=Keys.hmacShaKeyFor(keybytes);  //creates sign key using bytes
		this.expirytime=expirationTime;
		 
	}
	
	public String generateToken(String email) {
		Date now=new Date();  //current time
		
		Date expiration=new Date(now.getTime() + expirytime);  //time in milisecond and expirytime 
		return Jwts.builder().subject(email).issuedAt(now).
				expiration(expiration).signWith(secretKey).compact();
		
	}
	
	//to verfiy the token when user passed request to access the data
	public String Extractemail(String token) {
		return Jwts.parser()
				.verifyWith(secretKey)  //verifie using signed key
				.build()
				.parseSignedClaims(token)   //verifies the signature and expiration
				.getPayload().getSubject();   //extracts the email that is token
		
	}
	
	public long getExpirationTime() {
	    return expirytime;
	}
	
	public Instant getTokenExpiration(String token) {
	    Date expiration = Jwts.parser()
	            .verifyWith(secretKey)
	            .build()
	            .parseSignedClaims(token)
	            .getPayload()
	            .getExpiration();

	    return expiration.toInstant();
	}
	

public Instant getTokenIssuedAt(String token) {
    Date issuedAt = Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload()
            .getIssuedAt();

    return issuedAt.toInstant();
}

}
