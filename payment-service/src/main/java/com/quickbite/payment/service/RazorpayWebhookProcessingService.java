package com.quickbite.payment.service;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class RazorpayWebhookProcessingService {

	
	private final RazorpayWebhookService webhookService;
	private final PaymentConflictRecoveryService  recoveryService;


	public RazorpayWebhookProcessingService(RazorpayWebhookService webhookService,
			PaymentConflictRecoveryService recoveryService) {
		super();
		this.webhookService = webhookService;
		this.recoveryService = recoveryService;
	}
	
	public void processWebhook(String payload) {

	    try {
	        webhookService.processWebhook(payload);

	    } catch (ObjectOptimisticLockingFailureException ex) {
	        
	    	 JsonNode json = new ObjectMapper().readTree(payload);

	         JsonNode payment = json.path("payload")
	                 .path("payment")
	                 .path("entity");

	         String razorpayOrderId = payment.path("order_id").asString();

	         String razorpayPaymentId = payment.path("id").asString();

	         if (razorpayOrderId == null || razorpayOrderId.isBlank()
	                 || razorpayPaymentId == null || razorpayPaymentId.isBlank()) {
	             throw ex;
	         }

	         boolean alreadySuccessful =
	        		 recoveryService.isPaymentSuccessfull(
	                         razorpayOrderId, razorpayPaymentId);

	         if (alreadySuccessful) {
	             System.out.println(
	                     "Payment already completed by another request: "
	                     + razorpayPaymentId);
	             return;
	         }

	         throw ex;
	    }
	}
	
	
	
}
