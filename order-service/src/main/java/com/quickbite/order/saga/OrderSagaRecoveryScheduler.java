package com.quickbite.order.saga;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.quickbite.order.entity.Order;
import com.quickbite.order.entity.OrderSaga;
import com.quickbite.order.entity.OrderStatus;
import com.quickbite.order.entity.SagaStatus;
import com.quickbite.order.repository.OrderRepository;
import com.quickbite.order.repository.OrderSagaRepository;
import com.quickbite.order.service.OrderService;

@Component
public class OrderSagaRecoveryScheduler {

	
	private final OrderSagaRepository sagaRepository;
	
	private final OrderSagaOrchestrator orchestrator;
	
	private final OrderService orderService;
	
	private final OrderRepository orderRepository;

	public OrderSagaRecoveryScheduler(OrderSagaRepository sagaRepository,
			OrderSagaOrchestrator orchestrator,OrderService orderService
			,OrderRepository orderRepository
			) {
		super();
		this.sagaRepository = sagaRepository;
		this.orchestrator = orchestrator;
		this.orderService=orderService;
		this.orderRepository=orderRepository;
	}
	
	@Scheduled(fixedDelay = 30000,initialDelay = 30000)
	public void recoverPendingPayments() {
		
		
		 System.out.println("Saga Recovery Scheduler running at: " + LocalDateTime.now());
		
		LocalDateTime cutoff=LocalDateTime.now().minusMinutes(5);
		
		List<OrderSaga> sagas=sagaRepository.findByStatusInAndCreatedAtBefore(List.of(SagaStatus.PAYMENT_PENDING,SagaStatus.INVENTORY_RESERVED,SagaStatus.PAYMENT_SUCCESS), cutoff);
		
		 
		
		for(OrderSaga saga : sagas) {
			try {
				
				
				Long orderId=saga.getOrderId();
				
				Order order=orderRepository.findById(orderId).orElseThrow();
				
				if(order.getOrderStatus()!=OrderStatus.PENDING) {
					continue;
				}
				
				if(orchestrator.isPaymentSuccess(orderId)) {
					orderService.confirmOrderAfterPayment(orderId);
				}
			 
		}catch (Exception e) {
		 System.err.println("recovery failed for order : "  + saga.getOrderId() +" : " + e.getMessage());
		}
		}	
	}
	
	 @Scheduled(fixedDelay = 30000, initialDelay = 30000)
	    public void recoverInterruptedOrders() {

	        LocalDateTime cutoff =
	                LocalDateTime.now().minusMinutes(1);

	        List<Order> orders =
	                orderRepository.findByOrderStatusInAndUpdatedAtBefore(
	                        List.of(
	                                OrderStatus.CONFIRMING,
	                                OrderStatus.CANCELLING
	                        ), cutoff);

	        for (Order order : orders) {

	            try {

	                if (order.getOrderStatus() == OrderStatus.CONFIRMING) {

	                    orderService.confirmOrderAfterPayment(order.getId());

	                } else if (order.getOrderStatus() == OrderStatus.CANCELLING) {

	                    orderService.cancelOrder(order.getId());
	                }

	            } catch (Exception e) {

	                System.err.println("Order recovery failed: "
	                        + order.getId() + " : " + e.getMessage());
	            }
	        }
	    }
}
