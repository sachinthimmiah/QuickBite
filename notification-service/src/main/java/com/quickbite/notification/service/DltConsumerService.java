package com.quickbite.notification.service;

import java.time.LocalDateTime;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.quickbite.notification.dto.OrderEvent;
import com.quickbite.notification.entity.DltEvent;
import com.quickbite.notification.repository.DltEventRepository;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.JacksonException;

@Service
public class DltConsumerService {
	
	private final DltEventRepository dltEventRepository;
	
	private final ObjectMapper mapper;
	

	public DltConsumerService(DltEventRepository dltEventRepository, ObjectMapper mapper) {
		super();
		this.dltEventRepository = dltEventRepository;
		this.mapper = mapper;
	}


	@KafkaListener(
			topics = "quickbite-orders.DLT",
			 groupId = "quickbite-dlt-group",
			 containerFactory = "dltKafkaListenerContainerFactory"
			)
	public void readDltEvents(ConsumerRecord<String, OrderEvent> record) {
		
		OrderEvent event=record.value();
		
		boolean alreadyexist=dltEventRepository.existsBySourceTopicAndSourcePartitionAndSourceOffset(record.topic(),record.partition(), record.offset());
		
		if(alreadyexist) {
			System.out.println("event already exist");
			return;
		}
		
		try {
			
			DltEvent dltEvent=new DltEvent();
			
	    dltEvent.setOrderId(event.getOrderId());
	    
	    dltEvent.setEventType(event.getEventType().toString());
	    
	    
	    dltEvent.setEventPayload(mapper.writeValueAsString(event));
	    
	    
	   dltEvent.setStatus("PENDING");
	   
	   
	   dltEvent.setFailureReason("event processing failed and it is sent to dlt");
	   
	   dltEvent.setSourceTopic(record.topic());
	   
	   dltEvent.setSourcePartition(record.partition());
	   
	   dltEvent.setSourceOffset(record.offset());
	   
	   dltEvent.setReceivedAt(LocalDateTime.now());
	   
	   dltEventRepository.save(dltEvent);
	   
	   System.out.println("failed event saved in db");
	   
	   System.out.println("event id : " +  dltEvent.getId());
	   
	   System.out.println("order id : " +  dltEvent.getOrderId());
	   
	   
	   
	   
		}catch (JacksonException   e) {
			 throw new RuntimeException(" failed to convert event to json"  +  e);
		}
		
		
 
	}
}
