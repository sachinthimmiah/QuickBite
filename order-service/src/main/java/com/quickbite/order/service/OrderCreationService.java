package com.quickbite.order.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.order.entity.Order;
import com.quickbite.order.repository.OrderRepository;
import com.quickbite.order.saga.OrderSagaOrchestrator;

@Service
public class OrderCreationService {

	
	    private final OrderRepository orderRepository;
	    
	    private final OrderSagaOrchestrator orchestrator;

	    public OrderCreationService(
	            OrderRepository orderRepository,
	            OrderSagaOrchestrator orchestrator) {

	        this.orderRepository = orderRepository;
	        this.orchestrator = orchestrator;
	    }
	    
	    @Transactional
	   public Order createOrder(Order order) {
		   
		   Order saved=orderRepository.save(order);
		   
		   orchestrator.startaSaga(saved.getId());
		   return saved;
	   }
}
