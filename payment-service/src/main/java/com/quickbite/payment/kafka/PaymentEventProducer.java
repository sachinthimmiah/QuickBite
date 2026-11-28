package com.quickbite.payment.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.quickbite.payment.event.PaymentSucceededEvent;

@Service
public class PaymentEventProducer {

	private final KafkaTemplate<Object, Object> kafkaTemplate;

	public PaymentEventProducer(KafkaTemplate<Object,Object> kafkaTemplate) {
		super();
		this.kafkaTemplate = kafkaTemplate;
	}
	
	public void publishPaymentSuccess(PaymentSucceededEvent event) {
		
		kafkaTemplate.send("quickbite-payments",event.orderId().toString(),event).join();
	}
}
