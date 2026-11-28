package com.quickbite.payment.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.payment.entity.Payment;
import com.quickbite.payment.entity.PaymentStatus;
import com.quickbite.payment.repository.PaymentRepository;

@Service
public class PaymentConflictRecoveryService {

	
	private final PaymentRepository paymentRepository;

	public PaymentConflictRecoveryService(PaymentRepository paymentRepository) {
		super();
		this.paymentRepository = paymentRepository;
	}
	
	
	@Transactional(readOnly = true)
	public boolean isPaymentSuccessfull(String razorpayOrderId,String razorpayPaymentId) {
		
		
		return paymentRepository.findByRazorpayOrderId(razorpayOrderId)
				.map(payment -> payment.getStatus()==PaymentStatus.SUCCESS && razorpayPaymentId.equals(payment.getRazorpayPaymentId())).orElse(false);
				
	}
	
	
	@Transactional(readOnly = true)
	public Optional<Payment> findSuccessfulPayment(String razorpayOrderId,String razorpayPaymentId){
		
		 return paymentRepository.findByRazorpayOrderId(razorpayOrderId)
		            .filter(payment ->payment.getStatus() == PaymentStatus.SUCCESS && razorpayPaymentId.equals(
		                            payment.getRazorpayPaymentId()));
	}
}
