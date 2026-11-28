package com.quickbite.payment.service;

 

import org.springframework.stereotype.Service;


import com.quickbite.payment.entity.Payment;
import com.quickbite.payment.entity.PaymentRefund;
import com.quickbite.payment.entity.PaymentStatus;
import com.quickbite.payment.entity.RefundStatus;
import com.quickbite.payment.repository.PaymentRefundRepository;
import com.quickbite.payment.repository.PaymentRepository;
import com.razorpay.RazorpayException;
import com.razorpay.Refund;

 

@Service
public class PaymentRefundProcessingService {

	
	private final PaymentRefundRepository refundRepository;
	
	private final PaymentRefundService refundService;
	
	private final PaymentRepository paymentRepository;
	
	private final RazorpayService razorpayService;

	public PaymentRefundProcessingService(PaymentRefundRepository refundRepository, PaymentRefundService refundService,
			PaymentRepository paymentRepository, RazorpayService razorpayService) {
		super();
		this.refundRepository = refundRepository;
		this.refundService = refundService;
		this.paymentRepository = paymentRepository;
		this.razorpayService = razorpayService;
	}
	
	
	
	public void processRefund(Long refundId) throws RazorpayException {
		
		
		boolean claimed=refundService.claimRefundForProcessing(refundId);
		
		if(!claimed) {
			throw new IllegalStateException("cant able to claim refund");
		}
		
		PaymentRefund refund=refundRepository.findById(refundId).orElseThrow(()->
		new IllegalStateException("refund not allowed")
				);
		
		
		Payment payment=paymentRepository.findById(refund.getPaymentId()).orElseThrow(() ->
		new IllegalStateException("payment not found")
				);
		
		

		if(payment.getStatus()!=   PaymentStatus.SUCCESS ||payment.getRazorpayPaymentId() == null || payment.getRazorpayPaymentId().isBlank()) {
			throw new IllegalStateException("Razorpay PaymentId missing");
		}
		
		
		Refund razorpayrefund=razorpayService.createRazorpayRefund(payment.getRazorpayPaymentId(),payment.getAmount(), refund.getRefundRequestId());
	 
		
		String razorpayrefundid=razorpayrefund.get("id");
		String razorpaystatus=razorpayrefund.get("status");
		
		if (razorpayrefundid == null || razorpayrefundid.isBlank()) {
		    throw new IllegalStateException("Razorpay refund ID is missing");
		}
		
		RefundStatus refundStatus;
		
		if("processed".equalsIgnoreCase(razorpaystatus)) {
			refundStatus=RefundStatus.PROCESSED;
		}else if("pending".equalsIgnoreCase(razorpaystatus) || "created".equalsIgnoreCase(razorpaystatus)) {
			refundStatus=RefundStatus.PROCESSING;
		}else {
			
			refundService.updateRefundAfterRazorpay(refundId, razorpayrefundid, RefundStatus.PROCESSING);
			throw new IllegalStateException("refund requires reconciliation : " + razorpaystatus);
		}
		
		
		refundService.updateRefundAfterRazorpay(refundId, razorpayrefundid, refundStatus);
		
		if(refundStatus == RefundStatus.PROCESSED) {
			refundService.completeProcessedRefund(refundId);
		}
	}
	
	
	public String refundPayment(Long paymentId) throws RazorpayException {

	    PaymentRefund refund = refundService.createRefundRequest(paymentId);

	    if (refund.getStatus() == RefundStatus.PENDING) {
	        processRefund(refund.getId());
	    }

	    PaymentRefund updated = refundService.getRefundByPaymentId(paymentId);

	    if (updated.getStatus() == RefundStatus.PROCESSED) {
	        refundService.completeProcessedRefund(updated.getId());
	        return "PROCESSED";
	    }

	    return updated.getStatus().name();
	}
	
	
}
