package com.quickbite.order.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.quickbite.order.dto.OrderEvent;

@Service
public class OrderEventProducer {

	private final KafkaTemplate<String, OrderEvent> kafkaTemplate;

	public OrderEventProducer(KafkaTemplate<String, OrderEvent> kafkaTemplate) {
		super();
		this.kafkaTemplate = kafkaTemplate;
	}
	
	public void sendOrderEvent(OrderEvent orderEvent) {
		
		kafkaTemplate.send("quickbite-orders",orderEvent);
	}
}
