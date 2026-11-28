package com.quickbite.notification.service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.quickbite.notification.dto.OrderEvent;

@Service
public class OrderEventConsumer {

	
	private final NotificationService notificationService;
	
	public OrderEventConsumer(NotificationService notificationService) {
		super();
		this.notificationService = notificationService;
	}

	@KafkaListener(
			topics = "quickbite-orders",
			groupId = "quickbite-notification-group"
			)
	public void ConsumeOrderEvent(OrderEvent event) {
		 
		notificationService.sendOrderNotification(event);
	}
}
