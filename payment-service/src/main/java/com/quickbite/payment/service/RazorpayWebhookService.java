package com.quickbite.payment.service;

import java.math.BigDecimal;

import java.time.LocalDateTime;

 
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
 

import com.quickbite.payment.entity.Payment;
import com.quickbite.payment.entity.PaymentStatus;
 
import com.quickbite.payment.kafka.PaymentEventProducer;
import com.quickbite.payment.repository.PaymentRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class RazorpayWebhookService {

	
	private final PaymentRepository paymentRepository;
	
	private final PaymentEventProducer eventProducer;
	
	private final PaymentOutboxService outboxService;

	public RazorpayWebhookService(PaymentRepository paymentRepository,
			PaymentEventProducer eventProducer, PaymentOutboxService outboxService) {
		super();
		this.paymentRepository = paymentRepository;
		this.eventProducer=eventProducer;
		this.outboxService=outboxService;
	}
	
	
	@Transactional(rollbackFor = Exception.class)
	public void processWebhook(String payload) {
		
		  ObjectMapper objectMapper = new ObjectMapper();

		  JsonNode json = objectMapper.readTree(payload);

		  String event = json.path("event").asString();

		  
		  System.out.println("Razorpay webhook event: " + event);
		  
		  
		  if ("payment.captured".equals(event)) {

			    JsonNode payment = json.path("payload")
			            .path("payment")
			            .path("entity");
			    
			    
			    handlePaymentCaptured(payment);
	     
			}else if ("payment.failed".equals(event)) {

			    JsonNode payment = json.path("payload")
			            .path("payment")
			            .path("entity");

			    handlePaymentFailed(payment);
			    
			}else {
				
				System.out.println(" invalid  webhook event: " + event);
			}		
	}

	private void handlePaymentCaptured(JsonNode payment) {

	    String razorpayPaymentId = payment.path("id").asString();
	    String razorpayOrderId = payment.path("order_id").asString();
	    String status = payment.path("status").asString();
	    
	    
	    if(razorpayOrderId == null  || razorpayOrderId.isBlank() || razorpayPaymentId ==null || razorpayPaymentId.isBlank() || status ==null || status.isBlank()) {
	    	
	    	throw new IllegalArgumentException("fields are required for payment");
	    }

	    System.out.println("Payment ID: " + razorpayPaymentId);
	    System.out.println("Order ID: " + razorpayOrderId);
	    System.out.println("Status: " + status);
	    
	    
	    
	    
	    //check order id exist in db
	    Payment existingpayment=paymentRepository.findByRazorpayOrderId(razorpayOrderId).orElseThrow(()->
	    new IllegalStateException("payment not found for razorpay order :" + razorpayOrderId));
	    
	    
	    validateCaapturedPayment(payment,existingpayment,razorpayPaymentId);
	    
	    
	    //check duplicate payment status
	    if(existingpayment.getStatus()==PaymentStatus.SUCCESS) {
	    	System.out.println("payment is already done skiiping duplicate webhook: " + razorpayPaymentId);
	    	
	    	 return;
	    }
	    
	    validatePaymentStatus(existingpayment);
	    
	    
	    
        updatePaymentSuccess(existingpayment, razorpayPaymentId);
        
        
	    
		
	}

	
	private void updatePaymentSuccess(Payment existingpayment, String razorpayPaymentId) {
		
		
		   existingpayment.setRazorpayPaymentId(razorpayPaymentId);
		   existingpayment.setStatus(PaymentStatus.SUCCESS);
		   existingpayment.setUpdatedAt(LocalDateTime.now());
		    
		    
		   Payment saved= paymentRepository.save(existingpayment);
		    
		    
		    
		    outboxService.savePaymentSuccessEvent(saved);
	}


	private void validatePaymentStatus(Payment existingpayment) {
		   //avoid transition 
	    if(existingpayment.getStatus()!=PaymentStatus.CREATED && existingpayment.getStatus()!=PaymentStatus.PENDING) {
	    	
	    	throw new IllegalArgumentException("Cannot capture payment with status:" + existingpayment.getStatus());
	    }
	    
		
	}


	private void validateCaapturedPayment(JsonNode payment, Payment existingpayment, String razorpayPaymentId) {
		//check status is captured
	    
		 String status = payment.path("status").asString();
	    if(!"captured".equals(status)) {
	    	throw new IllegalArgumentException("invalid status : " +  status);
	    }
	    
	    
	    
	    JsonNode amountNode = payment.path("amount");

	    if (!amountNode.isIntegralNumber() || amountNode.asLong() <= 0) {
	        throw new IllegalArgumentException(
	                "Invalid or missing Razorpay payment amount"
	        );
	    }
	    
	    //check amount
	    long amountinpaise=payment.path("amount").asLong();
	    
	   
	    
	    BigDecimal receivedamnt=BigDecimal.valueOf(amountinpaise,2);
	    
	    
	    if(existingpayment.getAmount().compareTo(receivedamnt)!=0) {
	    	throw new IllegalArgumentException("payment amnt mismatch");
	    }
	    
	    
	    //check the currency
	    
	    String curr=payment.path("currency").asString();
	    
	    if (curr == null || curr.isBlank()) {
	        throw new IllegalArgumentException(
	                "Missing Razorpay payment currency"
	        );
	    }
	    
	    
	    if(!existingpayment.getCurrency().equals(curr)){
	    	throw new IllegalArgumentException("currency mismatch");
	    }
	    
	    
	    //check raxorpayementid
	    
	    String paymentid=existingpayment.getRazorpayPaymentId();
	    
	    if(paymentid!=null && !paymentid.equals(razorpayPaymentId)) {
	    	throw new IllegalArgumentException("payment id is mismatch");
	    }
	      
		
	}
	
	//failed
	private void handlePaymentFailed(JsonNode payment) {
		
		   String razorpayPaymentId = payment.path("id").asString();
		   String razorpayOrderId = payment.path("order_id").asString();
	       String status = payment.path("status").asString();
			    
			    
			    
		   if(razorpayOrderId == null  || razorpayOrderId.isBlank() || razorpayPaymentId ==null || razorpayPaymentId.isBlank() || status ==null || status.isBlank()) {
	    	
			  throw new IllegalArgumentException("fields are required for payment");
			  }

		   
		   if(!"failed".equals(status)) {
		    	throw new IllegalArgumentException("invalid failed payment status : " +  status);
		    }
		    
			    System.out.println("Payment ID: " + razorpayPaymentId);
			    System.out.println("Order ID: " + razorpayOrderId);
		 
			
			    Payment existingpayment=paymentRepository.findByRazorpayOrderId(razorpayOrderId).orElseThrow(()->
			    new IllegalStateException("payment not found for razorpay order :" + razorpayOrderId));
			    
			    validateFailedPayment(payment, existingpayment, razorpayPaymentId);
			    
			   
			    if (existingpayment.getStatus() == PaymentStatus.SUCCESS) {

			        System.out.println(
			            "Payment already successful. Ignoring failed webhook: "
			            + razorpayPaymentId
			        );

			        return;
			    }
			    
			    
			System.out.println("payment attempt failed : " + razorpayPaymentId + " keeping main status " + existingpayment.getStatus() + "to allow retry");
			    
			    
		}

	private void validateFailedPayment(
	        JsonNode payment,
	        Payment existingpayment,
	        String razorpayPaymentId) {

	    String status = payment.path("status").asString();

	    if (!"failed".equals(status)) {
	        throw new IllegalArgumentException(
	                "Invalid failed payment status: " + status);
	    }

	    JsonNode amountNode = payment.path("amount");

	    if (!amountNode.isIntegralNumber() || amountNode.asLong() <= 0) {
	        throw new IllegalArgumentException(
	                "Invalid or missing Razorpay payment amount");
	    }

	    long amountinpaise = amountNode.asLong();

	    BigDecimal receivedamnt =
	            BigDecimal.valueOf(amountinpaise, 2);

	    if (existingpayment.getAmount().compareTo(receivedamnt) != 0) {
	        throw new IllegalArgumentException("payment amnt mismatch");
	    }

	    String curr = payment.path("currency").asString();

	    if (curr == null || curr.isBlank()) {
	        throw new IllegalArgumentException(
	                "Missing Razorpay payment currency");
	    }

	    if (!existingpayment.getCurrency().equals(curr)) {
	        throw new IllegalArgumentException("currency mismatch");
	    }

	   
	       
	}
	
}
