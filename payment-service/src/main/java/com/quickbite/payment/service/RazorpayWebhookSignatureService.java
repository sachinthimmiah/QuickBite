package com.quickbite.payment.service;

import java.nio.charset.StandardCharsets;
 
import java.security.MessageDigest;
import java.util.HexFormat;
import java.security.GeneralSecurityException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RazorpayWebhookSignatureService {

	@Value("${razorpay.webhook.secret}")
	private String webhookSecret;
	
	public boolean verifySignature(String payload,String signature) {
		
		if(payload==null || signature==null) {
			return false;
		}
		
		try {
			
			//get the hmac algo
			Mac mac=Mac.getInstance("HmacSHA256");
			
			//preapre secret key for algo
			SecretKeySpec keySpec=new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8),"HmacSHA256");
			
			//config algo with secret
			mac.init(keySpec);
			
			//generated signature using payload , and webhook secret
			byte[] calculated=mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
			
			
			//convert the signature received to bytes
			byte[] received=HexFormat.of().parseHex(signature);
			
			
			//comparw both bytes are equal or not
			return MessageDigest.isEqual(calculated, received);
			
		}catch (IllegalArgumentException | GeneralSecurityException ex) {
			 return false;
		}
	}
}
