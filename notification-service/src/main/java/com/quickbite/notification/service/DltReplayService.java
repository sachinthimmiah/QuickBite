package com.quickbite.notification.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.quickbite.notification.dto.OrderEvent;
import com.quickbite.notification.entity.DltEvent;
import com.quickbite.notification.exception.EventNotFoundException;
import com.quickbite.notification.repository.DltEventRepository;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class DltReplayService {

	private final KafkaTemplate<Object,Object> kafkaTemplate;
	private final DltEventRepository dltEventRepository;
	private final ObjectMapper mapper;
	

	public DltReplayService(KafkaTemplate<Object, Object> kafkaTemplate, DltEventRepository dltEventRepository,
			ObjectMapper mapper) {
		super();
		this.kafkaTemplate = kafkaTemplate;
		this.dltEventRepository=dltEventRepository;
		this.mapper=mapper;
	}
	
	public void replayEvents(OrderEvent event) {

	    try {

	        kafkaTemplate.send("quickbite-orders", event).get();

	        System.out.println("dlt event replayed");

	        System.out.println("order id : " + event.getOrderId());

	    } catch (InterruptedException e) {

	        Thread.currentThread().interrupt();

	        throw new RuntimeException("Kafka replay was interrupted", e);

	    } catch (java.util.concurrent.ExecutionException e) {

	        throw new RuntimeException("Failed to replay DLT event", e);
	    }
	}
	
	public List<DltEvent> getAllDltEvents(){
		
		return dltEventRepository.findAll();
		
	}
	
	public void replayStoredEvent(Long id) {
		
		DltEvent dltEvent=dltEventRepository.findById(id).orElseThrow(()->
		new EventNotFoundException("event not found"));
		
		
		int updated=dltEventRepository.markAsReplaying(id);
		
		
		if(updated==0) {
			   throw new RuntimeException(
		                "Event is already replayed");
		}
		//after updating get the event data
		dltEvent = dltEventRepository.findById(id)
		        .orElseThrow(() ->
		                new EventNotFoundException("DLT event not found: " + id));
	 
		
		
		try {
			
			
			OrderEvent event=mapper.readValue(dltEvent.getEventPayload(),OrderEvent.class);
			
			kafkaTemplate.send("quickbite-orders",event).get();
			
			
			dltEvent.setStatus("REPLAYED");
			
			dltEvent.setReplayedAt(LocalDateTime.now());
			
			dltEvent.setFailureReason(null);
			
			dltEventRepository.save(dltEvent);
			
			System.out.println("event is replayed");
			
			System.out.println("id : "  + id);
			System.out.println("order id :  " + event.getOrderId());
			
			
		}catch (JacksonException | ExecutionException  e) {

            dltEvent.setStatus("REPLAY_FAILED");

            dltEvent.setFailureReason(e.getMessage());

            dltEventRepository.save(dltEvent);

            throw new RuntimeException("failed to replay dlt event",e);
		}catch (InterruptedException e) {
			//when intrrupt expections it clears status again we need to call interuupt 
			Thread.currentThread().interrupt();
			
			 dltEvent.setStatus("REPLAY_UNKNOWN");
			    dltEvent.setFailureReason(
			            "Replay outcome is unknown because the thread was interrupted. Manual verification required."
			    );

			    dltEventRepository.save(dltEvent);

			    throw new RuntimeException(
			            "Replay outcome is unknown. Verify Kafka before retrying", e
			    );
			
			
		}
		
		
	}
	
	public List<DltEvent> getEventsByStatus(String status) {
	    return dltEventRepository.findByStatus(status);
	}
	
	//check stuckked events
	public List<DltEvent> getStuckReplayEvents() {

	    LocalDateTime cutoff = LocalDateTime.now().minusMinutes(5);

	    return dltEventRepository.findByStatusAndReplayStartedAtBefore(
	            "REPLAYING",
	            cutoff
	    );
	}
	
	
	public void markStaleReplayAsUnknown(Long id) {

	    LocalDateTime cutoff = LocalDateTime.now().minusMinutes(5);

	    int updated = dltEventRepository.markStaleReplayAsUnknown(id, cutoff);

	    if (updated == 0) {
	        throw new EventNotFoundException(
	                "Event not found, not stuck, or already processed: " + id
	        );
	    }

	    System.out.println("Stale replay marked as REPLAY_UNKNOWN. ID: " + id);
	}
}
