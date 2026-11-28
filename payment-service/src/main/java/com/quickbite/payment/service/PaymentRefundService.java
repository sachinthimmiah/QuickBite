package com.quickbite.payment.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.payment.dto.AdminRefundResponse;
import com.quickbite.payment.entity.Payment;
import com.quickbite.payment.entity.PaymentRefund;
import com.quickbite.payment.entity.PaymentStatus;
import com.quickbite.payment.entity.RefundStatus;
import com.quickbite.payment.exception.PaymentNotFoundException;
import com.quickbite.payment.repository.PaymentRefundRepository;
import com.quickbite.payment.repository.PaymentRepository;
 

@Service
public class PaymentRefundService {

	
	private final PaymentRefundRepository refundRepository;
	
	private final PaymentRepository paymentRepository;

	public PaymentRefundService(PaymentRefundRepository refundRepository, PaymentRepository paymentRepository) {
		super();
		this.refundRepository = refundRepository;
		this.paymentRepository = paymentRepository;
	}
	
	
	@Transactional
	public PaymentRefund createRefundRequest(Long paymentId) {
		
		Payment payment=paymentRepository.findById(paymentId).orElseThrow(()->
		new PaymentNotFoundException("payment not found")
				);
		
		
	PaymentRefund refund=refundRepository.findByPaymentId(paymentId).orElse(null);
		
		if(refund!=null) {
			return refund;
		}
		
		
		if(payment.getStatus()!=PaymentStatus.SUCCESS) {
			throw new IllegalStateException("refund not allowed for this status : " + payment.getStatus());
		}
		
		if(payment.getRazorpayPaymentId() == null || payment.getRazorpayPaymentId().isBlank()) {
			throw new IllegalStateException("Razorpay PaymentId missing");
		}
		
		if(payment.getAmount() ==null || payment.getAmount().signum() <=0) {
			throw new IllegalStateException("invalid amount for refund");
		}
		
	
		
		PaymentRefund payrefund=new PaymentRefund();
		
		payrefund.setOrderId(payment.getOrderId());
		
		payrefund.setPaymentId(payment.getId());
		
		payrefund.setRefundRequestId(UUID.randomUUID().toString());
		
		payrefund.setAmount(payment.getAmount());
		
		payrefund.setStatus(RefundStatus.PENDING);
		
		payrefund.setCreatedAt(LocalDateTime.now());
		
		payrefund.setUpdatedAt(LocalDateTime.now());
		
		
		return refundRepository.save(payrefund);
		
	}
	
	@Transactional(readOnly = true)
	public List<AdminRefundResponse> getAllRefunds() {

	    return refundRepository
	            .findAllByOrderByCreatedAtDesc()
	            .stream()
	            .map(refund -> new AdminRefundResponse(

	                    refund.getId(),

	                    refund.getPaymentId(),

	                    refund.getOrderId(),

	                    refund.getRefundRequestId(),

	                    refund.getRazorpayRefundId(),

	                    refund.getAmount(),

	                    refund.getStatus(),

	                    refund.getFailureReason(),

	                    refund.getCreatedAt(),

	                    refund.getUpdatedAt()

	            ))
	            .toList();
	}
	
	@Transactional
	public boolean claimRefundForProcessing(Long refundId) {
		
		int updated=refundRepository.claimRefundForProcessing(refundId, RefundStatus.PENDING,RefundStatus.PROCESSING);
		
		
		return updated==1;
	}
	
	@Transactional
	public void updateRefundAfterRazorpay(Long refundId,String razorpayRefundId,RefundStatus status) {
		
		PaymentRefund refund=refundRepository.findById(refundId).orElseThrow(()->
		new IllegalStateException("refund not allowed")
				);
		
		if(refund.getStatus()!=RefundStatus.PROCESSING) {
			throw new IllegalStateException("refund not in processing state : " + refund.getStatus());
		}
		
		if(razorpayRefundId  == null || razorpayRefundId.isBlank()) {
			throw new IllegalStateException("Razorpay refundid missing");
		}
		
		   if (status != RefundStatus.PROCESSING
		            && status != RefundStatus.PROCESSED) {
		        throw new IllegalArgumentException(
		                "Invalid Razorpay refund status");
		    }
		   
		   
		   
		   refund.setRazorpayRefundId(razorpayRefundId);
		   refund.setStatus(status);
		   refund.setUpdatedAt(LocalDateTime.now());
		
		   refundRepository.save(refund);
	}
	
	@Transactional
public void completeProcessedRefund(Long refundId) {
		
		
		PaymentRefund refund=refundRepository.findById(refundId).orElseThrow(()->
		new IllegalStateException("refund not allowed")
				);
		
		
		if(refund.getStatus()!=RefundStatus.PROCESSED) {
			throw new IllegalStateException("refund not processed : "  );
		}
		
		Payment payment=paymentRepository.findById(refund.getPaymentId()).orElseThrow(() ->
		new IllegalStateException("payment not found")
				);
		
		
		if(payment.getStatus()==PaymentStatus.REFUNDED) {
			 return;
		}
		
		if(payment.getStatus()!=PaymentStatus.SUCCESS) {
			throw new IllegalStateException("Payment cannot be marked refunded: "  );
		}
		
		payment.setStatus(PaymentStatus.REFUNDED);
		payment.setUpdatedAt(LocalDateTime.now());
		
		
		paymentRepository.save(payment);
		
	}
	
	
	 @Transactional(readOnly = true)
	public PaymentRefund getRefundByPaymentId(Long paymentId) {
		return refundRepository.findByPaymentId(paymentId).orElseThrow(()->
          new IllegalArgumentException("refun not found")
				);
	}
	 
	
	
}
