package com.quickbite.payment.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.payment.service.RazorpayWebhookProcessingService;
import com.quickbite.payment.service.RazorpayWebhookSignatureService;

@RestController
@RequestMapping("/api/payments")
public class RazorpayWebhookController {

	private final RazorpayWebhookSignatureService signatureService;

	private final RazorpayWebhookProcessingService processingService;

	public RazorpayWebhookController(RazorpayWebhookSignatureService signatureService, 
			  RazorpayWebhookProcessingService processingService) {
		super();
		this.signatureService = signatureService;
		this.processingService=processingService;
	}
	
	@PostMapping("/webhook")
	public ResponseEntity<String> handleWebhook(@RequestBody String payload,@RequestHeader("X-Razorpay-Signature") String signature)
	{
		
		boolean valid=signatureService.verifySignature(payload, signature);
		
		if(!valid) {
			return ResponseEntity.status(401).body("invalid webhook signature");
		}
		
		try {
			processingService.processWebhook(payload);
			
			return ResponseEntity.ok("web hook received");
		}catch (ObjectOptimisticLockingFailureException  e) {
			 
			return ResponseEntity.status(503).body("webhook processing conflict, retry again");
		}catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

}