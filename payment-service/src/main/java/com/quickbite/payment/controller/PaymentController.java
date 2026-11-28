package com.quickbite.payment.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.payment.dto.CreatePaymentRequest;
import com.quickbite.payment.dto.CreatePaymentResponse;
import com.quickbite.payment.dto.PaymentResponse;
import com.quickbite.payment.dto.VerifyPaymentRequest;
import com.quickbite.payment.service.PaymentRefundProcessingService;
import com.quickbite.payment.service.PaymentService;
import com.quickbite.payment.service.PaymentVerificationProcessingService;
import com.razorpay.RazorpayException;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

	private final PaymentService paymentService;
	
	private final PaymentVerificationProcessingService processingService;
	
	private final PaymentRefundProcessingService refundProcessingService;

	public PaymentController(PaymentService paymentService,
			PaymentVerificationProcessingService processingService,
			PaymentRefundProcessingService refundProcessingService
			) {
		super();
		this.paymentService = paymentService;
		this.processingService= processingService;
		this.refundProcessingService=refundProcessingService;
	}
	
	
	@GetMapping("/{paymentId}")
	public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable Long paymentId){
		
		return ResponseEntity.ok(paymentService.getPaymentById(paymentId));
	}
	
	@GetMapping("/order/{orderId}")
	public ResponseEntity<List<PaymentResponse>> getPaymentsByOrderId(@PathVariable Long orderId){
		
		return ResponseEntity.ok(paymentService.getPaymentsByOrderId(orderId));
	}
	
	
	@PostMapping
	public ResponseEntity<CreatePaymentResponse> createPayment(@Valid @RequestBody CreatePaymentRequest request) throws RazorpayException{
		
		return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.createPayment(request));
	}
	
	@PostMapping("/verify")
	public ResponseEntity<PaymentResponse> verifyPayment(@Valid @RequestBody VerifyPaymentRequest request) throws RazorpayException{
			
			return ResponseEntity.ok(processingService.verifyPayment(request));
	}
	
	@PostMapping("/{paymentId}/refund")
	public ResponseEntity<String> refundPayment(
	        @PathVariable Long paymentId) throws RazorpayException {

	    String status = refundProcessingService.refundPayment(paymentId);

	    if ("PROCESSED".equals(status)) {
	        return ResponseEntity.ok(status);
	    }

	    return ResponseEntity.status(HttpStatus.ACCEPTED).body(status);
	}
	
	@PostMapping("/{paymentId}/reconcile")
	public ResponseEntity<PaymentResponse> reconcilePayment(
	        @PathVariable Long paymentId) throws RazorpayException {

	    return ResponseEntity.ok(
	            paymentService.reconcilePayment(paymentId));
	}
	
	@GetMapping("/admin/all")
	public ResponseEntity<List<PaymentResponse>> getAllPayments() {

	    return ResponseEntity.ok(
	            paymentService.getAllPayments());
	}
	
	
}
