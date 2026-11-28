package com.quickbite.gateway.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class GatewayIdentityService {

	 private final byte[] secret;
	 
	 public GatewayIdentityService(@Value("${quickbite.gateway.identity-secret}") String secret) {
		 
		 
		 this.secret=Base64.getDecoder().decode(secret);
		 
		 if(this.secret.length < 32) {
			 
			 throw new IllegalStateException("secret must be atleast 32 bytes");
		 }
	 }
	 
	 
	 public String createAssertion(String email,String method,String path) {
		 
		 long expiredAt=Instant.now().plusSeconds(30).getEpochSecond();
		 
		 String encoddemail=Base64.getUrlEncoder().withoutPadding().encodeToString(email.getBytes(StandardCharsets.UTF_8));
		 
		 
		 String payload = encoddemail + "." + expiredAt;
		 
		 String singedData = payload  + "\n" + method + "\n" + path;
		 
		 
		 try {
			 
			 
			 Mac mac=Mac.getInstance("HmacSHA256");
			 
			 mac.init(new SecretKeySpec(secret,"HmacSHA256"));
			 
			 
			 byte[] signatures = mac.doFinal(singedData.getBytes(StandardCharsets.UTF_8));
			 
			 String encodedsig=Base64.getUrlEncoder().withoutPadding().encodeToString(signatures);
			 
			 return payload + "." + encodedsig;
			 
		 }catch (Exception e) {
			 throw new IllegalStateException("Unable to sign Gateway identity", e);
		}
	 }
	
}
