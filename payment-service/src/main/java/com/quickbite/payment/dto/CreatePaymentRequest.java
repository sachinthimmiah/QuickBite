package com.quickbite.payment.dto;

import com.quickbite.payment.entity.PaymentMethod;

import jakarta.validation.constraints.NotNull;

public class CreatePaymentRequest {

	
	 @NotNull(message = "orderId  required")
	 private Long orderId;

	 @NotNull(message = "paymentMethod required")
	 private PaymentMethod paymentMethod;

	public Long getOrderId() {
		return orderId;
	}

	public void setOrderId(Long orderId) {
		this.orderId = orderId;
	}

	public PaymentMethod getPaymentMethod() {
		return paymentMethod;
	}

	public void setPaymentMethod(PaymentMethod paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

	 
	 
}
