package com.quickbite.order.service;

 

import java.util.List;

import org.springframework.stereotype.Service;

import com.quickbite.order.entity.OrderStatus;
import com.quickbite.order.repository.OrderRepository;

import jakarta.transaction.Transactional;

@Service
public class OrderConfirmationClaimService {

	 private final OrderRepository orderRepository;

	public OrderConfirmationClaimService(OrderRepository orderRepository) {
		super();
		this.orderRepository = orderRepository;
	}
	
	@Transactional
	public int cliamOrder(Long orderId) {
		
		return orderRepository.updateOrderStatusIfPending(orderId,OrderStatus.PENDING, OrderStatus.CONFIRMING);
	}
	
	@Transactional
	public int completeConfirmation(Long orderId) {
		
		return orderRepository.updateOrderStatusIfPending(orderId,OrderStatus.CONFIRMING, OrderStatus.CONFIRMED);
	}
	
	@Transactional
	public int claimCancellation(Long orderId) {
		
		return orderRepository.cancelOrderIfAllowed(orderId,List.of(OrderStatus.PENDING,OrderStatus.CONFIRMED),OrderStatus.CANCELLING);
	}
	
	@Transactional
	public int completeCancellation(Long orderId) {
		
		return orderRepository.updateOrderStatusIfPending(orderId, OrderStatus.CANCELLING,OrderStatus.CANCELLED);
	}
	
	
}
