package com.quickbite.payment.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.razorpay.Order;
import com.razorpay.Payment;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Refund;
import com.razorpay.Utils;

@Service
public class RazorpayService {

	private final RazorpayClient client;
	
	@Value("${razorpay.key.secret}")
	private String razorpayKeySecret;

	public RazorpayService(RazorpayClient client) {
		super();
		this.client = client;
	}
	
	public Order createRazorpayOrder(BigDecimal amount,String curreny) throws RazorpayException {
		
		
		long amountinPaise=amount.multiply(BigDecimal.valueOf(100)).setScale(0,RoundingMode.UNNECESSARY).longValueExact();
		
		JSONObject object=new JSONObject();
		
		object.put("amount", amountinPaise);
		object.put("currency", curreny);
		
		return client.orders.create(object);
	}
	
	//verify the payment with signature and json object
	public boolean verifyPaymentSignature(String razorpayOrderId,String razorpayPaymentId,String razorpaySignature) throws RazorpayException {
		
		
		JSONObject object=new JSONObject();
		
		object.put("razorpay_order_id", razorpayOrderId);
		object.put("razorpay_payment_id",razorpayPaymentId);
		object.put("razorpay_signature", razorpaySignature);
		
		return Utils.verifyPaymentSignature(object, razorpayKeySecret);
		
		
	}
	
	//fetch whether actucaly amount paid or not whether it succedd from razorpay side
	public Payment fetchRazorpayPayement(String razorpayPaymentId) throws RazorpayException {
		
		return client.payments.fetch(razorpayPaymentId);
	}
	
	
	public Refund createRazorpayRefund(String razorpayPaymentId,BigDecimal amount,String receipt) throws RazorpayException {
		
		long amntinpaise=amount.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
		
		JSONObject object=new JSONObject();
		
		object.put("amount",amntinpaise);
		
		object.put("speed", "normal");
		
		object.put("receipt", receipt);
		
		return client.payments.refund(razorpayPaymentId, object);
	}
	
	public Refund fetchRazorpayRefund(String razorpayrefundid) throws RazorpayException {
		
		if (razorpayrefundid == null || razorpayrefundid.isBlank()) {
		    throw new IllegalStateException("Razorpay refund ID is missing");
		}
		
		return client.refunds.fetch(razorpayrefundid);
	}
	
	
	public List<Payment> fetchPaymentsByRazorpayOrderId(
	        String razorpayOrderId) throws RazorpayException {

	    if (razorpayOrderId == null || razorpayOrderId.isBlank()) {
	        throw new IllegalArgumentException(
	                "Razorpay order ID is missing");
	    }

	    return client.orders.fetchPayments(razorpayOrderId);
	}
	
	public List<Refund> fetchRefundsByPaymentId(
	        String razorpayPaymentId) throws RazorpayException {

	    if (razorpayPaymentId == null || razorpayPaymentId.isBlank()) {
	        throw new IllegalArgumentException(
	                "Razorpay payment ID is missing");
	    }

	    return client.payments.fetchAllRefunds(razorpayPaymentId);
	}
	
	public Order fetchRazorpayOrder(String razorpayOrderId)
	        throws RazorpayException {

	    if (razorpayOrderId == null || razorpayOrderId.isBlank()) {
	        throw new IllegalArgumentException(
	                "Razorpay order ID is missing");
	    }

	    return client.orders.fetch(razorpayOrderId);
	}
	
	 
	
}
