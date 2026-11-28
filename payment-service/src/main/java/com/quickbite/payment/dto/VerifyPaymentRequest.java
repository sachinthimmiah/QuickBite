package com.quickbite.payment.dto;

import jakarta.validation.constraints.NotBlank;

public class VerifyPaymentRequest {

	
	  @NotBlank(message = "razorpay order id required")
	  private String razorpayOrderId;

	  @NotBlank(message = "razorpay payment id required")
	  private String razorpayPaymentId;

	  @NotBlank(message = "razorpay signature required")
	  private String razorpaySignature;

	public String getRazorpayOrderId() {
		return razorpayOrderId;
	}

	public void setRazorpayOrderId(String razorpayOrderId) {
		this.razorpayOrderId = razorpayOrderId;
	}

	public String getRazorpayPaymentId() {
		return razorpayPaymentId;
	}

	public void setRazorpayPaymentId(String razorpayPaymentId) {
		this.razorpayPaymentId = razorpayPaymentId;
	}

	public String getRazorpaySignature() {
		return razorpaySignature;
	}

	public void setRazorpaySignature(String razorpaySignature) {
		this.razorpaySignature = razorpaySignature;
	}
	  
	  
}
