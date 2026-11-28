package com.quickbite.payment.kafka;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.quickbite.payment.entity.PaymentOutboxEvent;
import com.quickbite.payment.event.PaymentSucceededEvent;
import com.quickbite.payment.repository.PaymentOutboxRepository;

@Service
public class PaymentOutboxPublisher {

	private final PaymentOutboxRepository outboxRepository;
	
    private final PaymentEventProducer eventProducer;

	public PaymentOutboxPublisher(PaymentOutboxRepository outboxRepository, PaymentEventProducer eventProducer) {
		super();
		this.outboxRepository = outboxRepository;
		this.eventProducer = eventProducer;
	}
    
	@Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {
    	
    	List<PaymentOutboxEvent> events=outboxRepository.findByStatusOrderByCreatedAtAsc("PENDING");
    	
    	for(PaymentOutboxEvent event:events) {
    		
    		try {
    			eventProducer.publishPaymentSuccess(new PaymentSucceededEvent(event.getPaymentId(),event.getOrderId()));
    			
    			event.setStatus("PUBLISHED");
    			event.setPublishedAt(LocalDateTime.now());
    			
    			outboxRepository.save(event);
    		}catch (Exception e) {
				 System.out.println("failed to publish events : " + event.getId());
			}
    	}
    	
    }
}
