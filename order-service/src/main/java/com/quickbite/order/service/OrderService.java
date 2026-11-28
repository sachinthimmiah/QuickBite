package com.quickbite.order.service;

import java.math.BigDecimal;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDateTime;
import java.util.List;

 
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.quickbite.order.dto.MenuItemResponse;
import com.quickbite.order.dto.OrderEvent;
import com.quickbite.order.dto.OrderEventType;
import com.quickbite.order.dto.OrderItemRequest;
import com.quickbite.order.dto.OrderItemResponse;
import com.quickbite.order.dto.OrderRequest;
import com.quickbite.order.dto.OrderResponse;
import com.quickbite.order.dto.PaymentResponse;
import com.quickbite.order.entity.Order;
import com.quickbite.order.entity.OrderItem;
import com.quickbite.order.entity.OrderStatus;
import com.quickbite.order.entity.SagaStatus;
import com.quickbite.order.exception.MenuItemNotAvailableException;
import com.quickbite.order.exception.OrderCancellationException;
import com.quickbite.order.exception.OrderNotFoundException;
import com.quickbite.order.kafka.OrderEventProducer;
import com.quickbite.order.repository.OrderRepository;
import com.quickbite.order.saga.OrderSagaOrchestrator;

@Service
public class OrderService {

	private final OrderRepository orderRepository;
	
	private  final RestaurantClient restaurantClient;
	
	private  final OrderEventProducer eventProducer;
	
	private final OrderSagaOrchestrator orchestrator;
	
	private final OrderCreationService orderCreationService;
	
	private final OrderConfirmationClaimService claimService;
	
	private final PaymentClient paymentClient;
	
	private final TransactionTemplate template;

	public OrderService(OrderRepository orderRepository,RestaurantClient restaurantClient,
			OrderEventProducer eventProducer,
			OrderSagaOrchestrator orchestrator,
			OrderCreationService orderCreationService,
			OrderConfirmationClaimService claimService,
			PaymentClient paymentClient,
			PlatformTransactionManager transactionManager
			) {
		super();
		this.orderRepository = orderRepository;
		this.restaurantClient=restaurantClient;
		this.eventProducer=eventProducer;
		this.orchestrator=orchestrator;
		this.orderCreationService=orderCreationService;
		this.claimService=claimService;
		this.paymentClient=paymentClient;
		this.template=new TransactionTemplate(transactionManager);
	}
	
	
	public OrderResponse placeOrder(OrderRequest request) {
		
		List<MenuItemResponse> availableitems=restaurantClient.getAvailableMenuItems(request.getRestaurantId());
		
		
		Order order=new Order();
		order.setUserId(request.getUserId());
		order.setRestaurantId(request.getRestaurantId());
		order.setOrderStatus(OrderStatus.PENDING);
		order.setCreatedAt(LocalDateTime.now());
		
		
		BigDecimal totalAmount=BigDecimal.ZERO;
		
		
		//to check the whether requested menu item is available
		for(OrderItemRequest itemRequest:request.getItems()) {
			
			MenuItemResponse menuItem=null;
			
			for(MenuItemResponse availableitem : availableitems) {
				
				if(availableitem.getId().equals(itemRequest.getMenuItemId())) {
					menuItem=availableitem;
					break;
				}
			}
			
			//check menuitem is available or not
			if(menuItem==null || !menuItem.getRestaurantId().equals(request.getRestaurantId())) {
				throw new MenuItemNotAvailableException("menu item is not available for this restaurant: " +itemRequest.getMenuItemId());
			}
			
			OrderItem existingitem=null;
			
			for(OrderItem orderItem : order.getOrderItems()) {
				if(orderItem.getMenuItemId().equals(itemRequest.getMenuItemId())) {
					existingitem=orderItem;
					break;
				}
			}
			
			
			if(existingitem!=null) {
				
				
				existingitem.setQuantity(existingitem.getQuantity() + itemRequest.getQuantity());
				
				BigDecimal subtotal=existingitem.getPrice().multiply(BigDecimal.valueOf(existingitem.getQuantity()));
				
				existingitem.setSubtotal(subtotal);
				
				totalAmount=totalAmount.add(existingitem.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity())));
				
				
				
			}else {
				
			
			
			//calculate subtotal
			BigDecimal subtotal=menuItem.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity()));
			
			
			//create the order item
			OrderItem orderItem=new OrderItem();
			
			orderItem.setMenuItemId(menuItem.getId());
			orderItem.setPrice(menuItem.getPrice());
			orderItem.setItemName(menuItem.getName());
			orderItem.setQuantity(itemRequest.getQuantity());
			orderItem.setSubtotal(subtotal);
			orderItem.setOrder(order);
			
			order.getOrderItems().add(orderItem);
			
			totalAmount=totalAmount.add(subtotal);
			
		}
		
			}
		order.setTotalAmount(totalAmount);
		
		Order savedOrder=orderCreationService.createOrder(order);
		
		orchestrator.reserveInventoryForOrder(savedOrder.getId());
		
	 
		
		//create the orderevent
		OrderEvent orderEvent=new OrderEvent();
		
		orderEvent.setEventType(OrderEventType.ORDER_CREATED);
		
		orderEvent.setUserId(savedOrder.getUserId());
		orderEvent.setOrderId(savedOrder.getId());
		orderEvent.setOrderStatus(savedOrder.getOrderStatus().name());
		orderEvent.setRestaurantId(savedOrder.getRestaurantId());
		orderEvent.setTotalAmount(savedOrder.getTotalAmount());
		orderEvent.setCreatedAt(savedOrder.getCreatedAt());
		
		//publishing the event to kafka
		eventProducer.sendOrderEvent(orderEvent);
		
		
		return mapOrderResponse(savedOrder);
	}
	
	
 
	public List<OrderResponse> getOrdersByUserId(Long userId){
		
		List<Order> responses=orderRepository.findByUserId(userId);
		
		return responses.stream().map(this::mapOrderResponse).toList();
	}

	
	 
	public OrderResponse cancelOrder(Long orderId) {
		
		Order order=orderRepository.findWithItemsById(orderId).orElseThrow(()->
		new OrderNotFoundException("Order not found"));
		
		
		if(order.getOrderStatus()==OrderStatus.DELIVERED) {
			throw new OrderCancellationException("Delivered order cannot be cancelled");
		}
		
		if(order.getOrderStatus()==OrderStatus.CANCELLED) {
			throw new OrderCancellationException("Order is already cancelled");
		}
 	
		
		if(order.getOrderStatus()!=OrderStatus.CANCELLING) {
			
			int updated=claimService.claimCancellation(orderId);
			
			if(updated!=1) {
				
				throw new OrderCancellationException("order cannot be cancelled in current status : " + order.getOrderStatus());
				
			}
		}
		
		
	 
		orchestrator.releaseInventoryReservations(orderId);
 
		
		if(!refundCapturedPayments(orderId)) {
			
			return mapOrderResponse(loadOrder(orderId));
		}
		
	template.executeWithoutResult(result -> {
		
	int updated=claimService.completeCancellation(orderId);
		
		
		if(updated!=1) {
			throw new OrderCancellationException("Failed to complete cancellation for order: " + orderId );
		}
		
		orchestrator.updateSagaStatus(orderId,SagaStatus.COMPENSATED);
		
	});
		
 
		
		Order cancelledOrder=orderRepository.findWithItemsById(orderId).orElseThrow(()->
		new OrderNotFoundException("order not found"));
		
		OrderEvent event=new OrderEvent();
		
		event.setEventType(OrderEventType.ORDER_CANCELLED);
		
		event.setOrderId(cancelledOrder.getId());
		event.setUserId(cancelledOrder.getUserId());
		event.setRestaurantId(cancelledOrder.getRestaurantId());
		event.setOrderStatus(cancelledOrder.getOrderStatus().name());
		event.setTotalAmount(cancelledOrder.getTotalAmount());
		event.setCreatedAt(cancelledOrder.getCreatedAt());
		
		//sending cancelation event
		eventProducer.sendOrderEvent(event);
		
		return mapOrderResponse(cancelledOrder);
		
	}
	
	private Order loadOrder(Long orderId) {
		
		
		return orderRepository.findWithItemsById(orderId).orElseThrow(()->
		new OrderNotFoundException("order not found")
				);
	}
	
	@Transactional
	public OrderResponse updateOrderStatus(Long orderId,OrderStatus newStatus) {
		
		
		Order order=orderRepository.findById(orderId).orElseThrow(()->
		new OrderNotFoundException("Order not found"));
		
		if(order.getOrderStatus()==OrderStatus.CANCELLED) {
			throw new OrderCancellationException("Cancelled order status cannot be changed");
		}
		
		if(newStatus==null) {
			throw new OrderCancellationException("Order status cannot be null");
		}
		
		OrderStatus expectedOrderStatus;
		
		
		switch (order.getOrderStatus()) {
		case PENDING: 
			
			 throw new OrderCancellationException(
				        "Order confirmation must happen through payment workflow"
				    );
			
		case CONFIRMED:
			
			expectedOrderStatus=OrderStatus.PREPARING;
			break;
			
		case PREPARING:
			
			expectedOrderStatus=OrderStatus.READY;
			break;
			
		case READY:
			
			expectedOrderStatus=OrderStatus.OUT_FOR_DELIVERY;
			break;
			
		case OUT_FOR_DELIVERY:
			
			expectedOrderStatus=OrderStatus.DELIVERED;
			break;
			
		case DELIVERED:
			throw new OrderCancellationException("Delivered order status cannot be changed");
			
		case CANCELLED:
			throw new OrderCancellationException("Cancelled order status cannot be changed");
		default:
			throw new OrderCancellationException("invalid order status");
		}
		
		if(newStatus !=expectedOrderStatus) {
			throw new OrderCancellationException("Invalid status transition. Expected: " + expectedOrderStatus);
		}
		
		
//		order.setOrderStatus(newStatus);
//		order.setUpdatedAt(LocalDateTime.now());
//		
//		Order updateorder=orderRepository.save(order);
		
		int updated = orderRepository.updateOrderStatusIfCurrent(
		        orderId,
		        order.getOrderStatus(),
		        newStatus,
		        LocalDateTime.now()
		);

		if (updated != 1) {
		    throw new OrderCancellationException(
		            "Order status changed by another request. Please try again."
		    );
		}

		Order updateorder = orderRepository.findById(orderId)
		        .orElseThrow(() ->
		                new OrderNotFoundException("Order not found"));
		
	
		OrderEvent event=new OrderEvent();
		
 
		
		
		switch (newStatus) {
		case CONFIRMED: 
			event.setEventType(OrderEventType.ORDER_CONFIRMED);
			break;
		case PREPARING:
			event.setEventType(OrderEventType.ORDER_PREPARING);
			break;
		case READY:
			event.setEventType(OrderEventType.ORDER_READY_FOR_PICKUP);
			break;
		case OUT_FOR_DELIVERY:
			event.setEventType(OrderEventType.ORDER_OUT_FOR_DELIVERY);
			break;
		case DELIVERED:
			event.setEventType(OrderEventType.ORDER_DELIVERED);
			break;
		default:
			event.setEventType(OrderEventType.ORDER_STATUS_UPDATED);
			 
		}
		
		
		event.setOrderId(updateorder.getId());
		event.setUserId(updateorder.getUserId());
		event.setRestaurantId(updateorder.getRestaurantId());
		event.setOrderStatus(updateorder.getOrderStatus().name());
		event.setTotalAmount(updateorder.getTotalAmount());
		event.setCreatedAt(updateorder.getCreatedAt());
		
		//send updated event
		eventProducer.sendOrderEvent(event);
		
		
		return mapOrderResponse(updateorder);
		}
	
	
	
	 
	public OrderResponse confirmOrderAfterPayment(Long orderId) {
		
		 
		
		Order current=loadOrder(orderId);
		
		if(current.getOrderStatus()==OrderStatus.PENDING || current.getOrderStatus()==OrderStatus.CONFIRMING) {
			
			if(!orchestrator.isPaymentSuccess(orderId)) {
				
				throw new IllegalStateException("Successful payment not found :" + orderId);
			}
		}
		
		int updated=claimService.cliamOrder(orderId);
		
	if(updated==0) {
			
			Order  order=orderRepository.findWithItemsById(orderId).orElseThrow(()->
			new OrderNotFoundException("order not found for id : " + orderId));
			
			
			
			if(order.getOrderStatus()==OrderStatus.CANCELLING) {
				
				return cancelOrder(orderId);
			}
			
			if(order.getOrderStatus()==OrderStatus.CANCELLED) {
				
				refundCapturedPayments(orderId);
				
				return mapOrderResponse(loadOrder(orderId));
			}
			
			if(order.getOrderStatus()==OrderStatus.CONFIRMED) {
				
				
				template.executeWithoutResult(result -> {
					Order lockorder=orderRepository.findByIdForUpdate(orderId).orElseThrow(()->
					new OrderNotFoundException("order not found")
							);
					
					if(lockorder.getOrderStatus()==OrderStatus.CONFIRMED) {
						
						orchestrator.updateSagaStatus(orderId,SagaStatus.COMPLETED);
					}
					
					
				});
					
				return mapOrderResponse(loadOrder(orderId));
			}
			
			
			
			
         if(order.getOrderStatus()!=OrderStatus.CONFIRMING) {
        	 throw new OrderCancellationException("order cannot be confirmed, current status : " +  order.getOrderStatus());
				 
			}
			
			
		}
		
	 
    orchestrator.confirmInventoryReservations(orderId);
		    
		    template.executeWithoutResult(result ->
		    
		    		{
		    			
		    			
		    		    int completed = claimService.completeConfirmation(orderId);
		    		    
		    		    if (completed != 1) {
		    		        throw new IllegalStateException(
		    		                "Failed to complete order confirmation: " + orderId
		    		        );
		    		    }
		    		    
		    		    orchestrator.updateSagaStatus(orderId,SagaStatus.COMPLETED);
		    			
		    		});
		
		
		Order  order=orderRepository.findWithItemsById(orderId).orElseThrow(()->
		new OrderNotFoundException("order not found for id : " + orderId));
		
		OrderEvent event=new OrderEvent();
		
		event.setEventType(OrderEventType.ORDER_CONFIRMED);
		event.setOrderId(order.getId());
		event.setUserId(order.getUserId());
		event.setRestaurantId(order.getRestaurantId());
		event.setOrderStatus(OrderStatus.CONFIRMED.name());
		event.setTotalAmount(order.getTotalAmount());
		event.setCreatedAt(order.getCreatedAt());
		
		
		eventProducer.sendOrderEvent(event);
			
		return mapOrderResponse(order);	
	}
	
	
	private boolean refundCapturedPayments(Long orderId) {
		
		List<PaymentResponse> payments=paymentClient.getPaymentsByOrderId(orderId);
		
		boolean completed=true;
		
		for(PaymentResponse payment:payments) {
			
			
			if("SUCCESS".equals(payment.getStatus())) {
				
				String refundStatus=paymentClient.refundPayment(payment.getId());
				
				if(!"PROCESSED".equals(refundStatus)) {
					
					
					completed=false;
				}
			}
		}
		
		return completed;
	}
	public OrderResponse getOrderById(Long orderId) {
		
		Order order=orderRepository.findById(orderId).orElseThrow(()->
		new OrderNotFoundException("order not found"));
		
		return mapOrderResponse(order);
		
	}
	
	@Transactional(readOnly = true)
	public List<OrderResponse> getOrdersByRestaurantId(
	        Long restaurantId) {

	    List<Order> orders =
	            orderRepository
	            .findByRestaurantIdOrderByCreatedAtDesc(
	                    restaurantId);

	    return orders.stream()
	            .map(this::mapOrderResponse)
	            .toList();
	}
	
	@Transactional(readOnly = true)
	public List<OrderResponse> getAllOrders() {

	    return orderRepository
	            .findAllByOrderByCreatedAtDesc()
	            .stream()
	            .map(this::mapOrderResponse)
	            .toList();
	}
	
	private OrderResponse mapOrderResponse(Order savedOrder) {
		
		OrderResponse response=new OrderResponse();
		
		
		response.setOrderId(savedOrder.getId());
		response.setRestaurantId(savedOrder.getRestaurantId());
		response.setUserId(savedOrder.getUserId());
		response.setTotalAmount(savedOrder.getTotalAmount());
		response.setOrderStatus(savedOrder.getOrderStatus());
		response.setCreatedAt(savedOrder.getCreatedAt());
		
	 
		List<OrderItemResponse> responseitems=savedOrder.getOrderItems()
				.stream().map(item -> {
					
					OrderItemResponse itemResponse=new OrderItemResponse();
					
					itemResponse.setItemName(item.getItemName());
					itemResponse.setMenuItemId(item.getMenuItemId());
					itemResponse.setPrice(item.getPrice());
					itemResponse.setQuantity(item.getQuantity());
					itemResponse.setSubtotal(item.getSubtotal());
					
					return itemResponse;
					
				}).toList();
		
		
		response.setItems(responseitems);
		
		return  response;
	}
	
	
	
}
