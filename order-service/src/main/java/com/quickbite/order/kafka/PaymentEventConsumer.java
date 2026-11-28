package com.quickbite.order.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.quickbite.order.entity.PaymentSucceededEvent;
import com.quickbite.order.service.OrderService;

@Service
public class PaymentEventConsumer {

	private final OrderService orderService;

	public PaymentEventConsumer(OrderService orderService) {
		super();
		this.orderService = orderService;
	}
	
	@KafkaListener(topics = "quickbite-payments")
	public void consumePaymentSuccess(PaymentSucceededEvent event) {
		
		orderService.confirmOrderAfterPayment(event.orderId());
	}
}
