package com.quickbite.payment.service;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import com.quickbite.payment.dto.PaymentResponse;
import com.quickbite.payment.dto.VerifyPaymentRequest;
import com.razorpay.RazorpayException;

@Service
public class PaymentVerificationProcessingService {

	  private final PaymentService paymentService;
	  
	  private final PaymentConflictRecoveryService recoveryService;

	  public PaymentVerificationProcessingService(
	            PaymentService paymentService,
	            PaymentConflictRecoveryService recoveryService) {

	        this.paymentService = paymentService;
	        this.recoveryService = recoveryService;
	    }
	    
	    
	  public PaymentResponse verifyPayment(VerifyPaymentRequest request)
	            throws RazorpayException {

	         try {
	            return paymentService.verifyPayment(request);

	        } catch (ObjectOptimisticLockingFailureException ex) {
	            
	        	
	        	  return recoveryService.findSuccessfulPayment(
	                      request.getRazorpayOrderId(),
	                      request.getRazorpayPaymentId()
	              )
	              .map(payment -> paymentService.getPaymentById(payment.getId()))
	              .orElseThrow(() -> ex);
	        }
	    }    
}
