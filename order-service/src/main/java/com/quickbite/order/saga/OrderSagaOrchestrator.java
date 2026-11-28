package com.quickbite.order.saga;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.kafka.common.errors.IllegalSaslStateException;
import org.springframework.stereotype.Service;

import com.quickbite.order.dto.InventoryReservationResponse;
import com.quickbite.order.dto.PaymentResponse;
import com.quickbite.order.dto.ReserveStockRequest;
import com.quickbite.order.entity.Order;
import com.quickbite.order.entity.OrderItem;
import com.quickbite.order.entity.OrderSaga;
import com.quickbite.order.entity.OrderSagaReservation;
import com.quickbite.order.entity.OrderStatus;
import com.quickbite.order.entity.SagaStatus;
import com.quickbite.order.exception.InventoryReservationNotFoundException;
import com.quickbite.order.exception.OrderNotFoundException;
import com.quickbite.order.repository.OrderRepository;
import com.quickbite.order.repository.OrderSagaRepository;
import com.quickbite.order.repository.OrderSagaReservationRepository;
import com.quickbite.order.service.InventoryClient;
import com.quickbite.order.service.PaymentClient;

@Service
public class OrderSagaOrchestrator {

	private final OrderSagaRepository sagaRepository;
	
	private final OrderSagaReservationRepository reservationRepository;
	
	private final InventoryClient client;
	
	private final OrderRepository orderRepository;
	
	private final PaymentClient paymentClient;
	

	public OrderSagaOrchestrator(OrderSagaRepository sagaRepository,
			OrderSagaReservationRepository reservationRepository,
			InventoryClient client,OrderRepository orderRepository,PaymentClient paymentClient) {
		super();
		this.sagaRepository = sagaRepository;
		this.reservationRepository=reservationRepository;
		this.client=client;
		this.orderRepository=orderRepository;
		this.paymentClient=paymentClient;
		
	}
	
	
	public OrderSaga startaSaga(Long orderId) {
		
		
		OrderSaga saga=new OrderSaga();
		
		saga.setOrderId(orderId);
		saga.setStatus(SagaStatus.STARTED);
		saga.setCreatedAt(LocalDateTime.now());
		saga.setUpdatedAt(LocalDateTime.now());
		
		
		return sagaRepository.save(saga);
	}
	
	//save reseravtion
	public OrderSagaReservation saveReservation(InventoryReservationResponse response) {
		
		OrderSagaReservation reservation=new OrderSagaReservation();
		
		reservation.setOrderId(response.getOrderId());
		reservation.setMenuItemId(response.getMenuItemId());
		reservation.setReservationId(response.getId());
		
		
		return reservationRepository.save(reservation);
	}
	
	//get list of reservation
	public List<OrderSagaReservation> getReservations(Long orderId){
		
		return reservationRepository.findByOrderId(orderId);
	}
	
	
	//reservation confirm
	public void confirmInventoryReservations(Long orderId) {
		
		List<OrderSagaReservation> reservations=getReservations(orderId);
		
		if(reservations.isEmpty()) {
			throw new  InventoryReservationNotFoundException("no inventory reservation foudnd for : " + orderId);
		}
		
		for(OrderSagaReservation reservation : reservations) {
			
			InventoryReservationResponse response=client.getReservationById(reservation.getReservationId());
			
			if(response==null) {
				throw new IllegalStateException("null response while confirming reservation :"  + reservation.getReservationId());
			}
			
			if("CONFIRMED".equals(response.getStatus())) {
				continue;
			}
			
			if(!"RESERVED".equals(response.getStatus())) {
				throw new IllegalStateException("cannot confirm reservation");
			}
			
			InventoryReservationResponse confirmed = client.confirmReservation(reservation.getReservationId());

			if (confirmed == null || !"CONFIRMED".equals(confirmed.getStatus())) {
			    throw new IllegalStateException("Inventory confirmation failed for reservation: " + reservation.getReservationId()
			    );
			}
		}
	}
	
	//release reserved data
     public void releaseInventoryReservations(Long orderId) {
		
		List<OrderSagaReservation> reservations=getReservations(orderId);
		
		if(reservations.isEmpty()) {
			return;
		}
		
		RuntimeException exception=null;
		
		for(OrderSagaReservation reservation : reservations) {
			
			
            try {
            	
            	InventoryReservationResponse response=client.getReservationById(reservation.getReservationId());
    			
                if(response==null) {
                	throw new IllegalStateException("null resposne for reservation : " + reservation.getReservationId());
                }
                
                
    			if("RELEASED".equals(response.getStatus()) || "CANCELLED".equals(response.getStatus())) {
    				continue;
    			}
    			
    			if("CONFIRMED".equals(response.getStatus())) {
    				client.cancelConfirmReservation(reservation.getReservationId());
    				continue;
    			}
    			
    			
    			if("RESERVED".equals(response.getStatus())) {
    				client.releaseReservation(reservation.getReservationId());
    				continue;
    			}
    			
    		
    			throw new IllegalStateException("cannot release reservation with status :" + response.getStatus());
    			
    			 
            }catch (Exception e) {
				 RuntimeException fail=new IllegalStateException("failed to release reservation : " + reservation.getReservationId(),e);
				 
				 if(exception==null) {
					 exception=fail;
				 }else {
					 exception.addSuppressed(fail);
				 }
			}
		}
		
		if(exception!=null) {
			throw exception;
		}
	}
     
     //get order with there items 
     public Order getOrder(Long orderId) {
    	 
    	 return orderRepository.findWithItemsById(orderId).orElseThrow(()->
    	 new OrderNotFoundException("order not found"));
     }
     
     public void reserveInventoryForOrder(Long orderId) {
    	 
    	 Order order=getOrder(orderId);
    	 
    	 
    	 validateOrderItems(order);
    	 
    try {
    	
   	 for(OrderItem item : order.getOrderItems()) {
		 

		 boolean checkreserved=getReservations(orderId).stream()
				 .anyMatch(reservation -> reservation.getMenuItemId().equals(item.getMenuItemId()));
		 
		 if(checkreserved) {
			 continue;
		 }
			
		 
		 InventoryReservationResponse  response=client.getReservationByOrderAndItem(orderId,order.getRestaurantId(),item.getMenuItemId());
		 
		 if(response ==null) {
			 
			 ReserveStockRequest request=new ReserveStockRequest(order.getId(),order.getRestaurantId(),item.getMenuItemId(),item.getQuantity());
		 
		 
		 response=client.reserveStock(request);
				 
		 }
		 
		 if (response == null) {
			    throw new IllegalStateException(
			        "Inventory Service returned a null reservation for menu item: "
			                + item.getMenuItemId()
			    );
			}
		 
		 
		 if(!response.getQuantity().equals(item.getQuantity())) {
			 throw new IllegalStateException("quantity mismatch");
		 }
		 
		 
		 
		 if(!"RESERVED".equals(response.getStatus())) {
				throw new IllegalStateException("Invalid  inventory reservation status");
			}
		 
		 saveReservation(response);
		 
		 
	 }
   	 
   	  //save with inventory reserved
   	updateSagaStatus(orderId,SagaStatus.INVENTORY_RESERVED);
    	
    } catch (Exception e) {
    	
    	compensate(orderId,e);
    	
    	throw e;
    }
    	 
     }
     
     private void compensate(Long orderId, Exception e) {
    	 
    	 
    	 
    	 
    	 Order order=getOrder(orderId);
    	 
    	 if (order.getOrderStatus() == OrderStatus.CONFIRMED || order.getOrderStatus() == OrderStatus.CANCELLED
    		        || order.getOrderStatus() == OrderStatus.PREPARING
    		        || order.getOrderStatus() == OrderStatus.READY
    		        || order.getOrderStatus() == OrderStatus.OUT_FOR_DELIVERY
    		        || order.getOrderStatus() == OrderStatus.DELIVERED) {
    		 throw new IllegalStateException("Cannot compensate inventory for an active confirmed order: " + orderId);
    	 }
		 
    	 safeUpdateSagaStatus(orderId, SagaStatus.COMPENSATING,e);
    	 
    	 boolean compensationFailed = false;
    	 
    	 try {
    		 
    		 releaseInventoryReservations(orderId);
    	 }catch (Exception compensationexpec) {
			
    		 e.addSuppressed(compensationexpec);
    		 compensationFailed=true;
		}
    	 
    	 
    	 try {
    		 releaseUntrackedReservations(orderId);
    	 }catch (Exception ex) {
			e.addSuppressed(ex);
			compensationFailed=true;
		}
    	 
    	 if(compensationFailed) {
    		 safeUpdateSagaStatus(orderId, SagaStatus.FAILED, e);
    	 }else {
    		 safeUpdateSagaStatus(orderId, SagaStatus.COMPENSATED, e);
    	 }
		
	}


	public void validateOrderItems(Order order) {

    	 if(order.getOrderItems() ==null  || order.getOrderItems().isEmpty()) {
    		 throw new IllegalStateException("no item found for order : " +  order.getId());
    	 }
    	 
    	 
    	 for(OrderItem item : order.getOrderItems()) {
    		 
    		 if(item.getMenuItemId() == null || item.getMenuItemId() <=0) {
    			 throw new IllegalStateException("invalid menu item for order : " + item.getOrder());
    		 }
    		 
    		 
    		 if(item.getQuantity() == null || item.getQuantity() <=0) {
    			 throw new IllegalStateException("invalid quantity for menu item :" + item.getMenuItemId());
    		 }
    		 
    	 }
    	    
    	}
     
     
    public void  updateSagaStatus(Long orderId,SagaStatus status) {
    	
    	OrderSaga saga=sagaRepository.findByOrderId(orderId).orElseThrow(()->
    	new OrderNotFoundException("order not found : " + orderId));
    	
    	
    	saga.setStatus(status);
    	saga.setUpdatedAt(LocalDateTime.now());
    	
    	sagaRepository.save(saga);
    	
    }
    
    private void releaseUntrackedReservations(Long orderId) {
    	
    	Order order=getOrder(orderId);
    	
    	RuntimeException exception=null;
    	
	for(OrderItem item:order.getOrderItems()) {
    		
    		
    		try {
    			InventoryReservationResponse response=client.getReservationByOrderAndItem(orderId, order.getRestaurantId(),item.getMenuItemId());
        		
        		if(response==null) {
        			continue;
        		}
        		
        		  if ("RELEASED".equals(response.getStatus()) ||  "CANCELLED".equals(response.getStatus())) {
                      continue;
                  }
        		  
        		if("RESERVED".equals(response.getStatus())) {
        			client.releaseReservation(response.getId());
        		}else {
        			throw new IllegalStateException("cannot release reservation : " +response.getId() + "status : " +  response.getStatus());
        		}
        		
    		}catch (Exception e) {
	 RuntimeException fail=new IllegalStateException("Failed to compensate inventory for menu item : " + item.getMenuItemId(),e);
				 
				 if(exception==null) {
					 exception=fail;
				 }else {
					 exception.addSuppressed(fail);
				 }
			}
		}
		
		if(exception!=null) {
			throw exception;
		} 
    			
    			
}
    	   
    private void safeUpdateSagaStatus(Long orderId, SagaStatus status, Exception originalException) {

        try {

            updateSagaStatus(orderId, status);

        } catch (Exception statusException) {

            if (statusException != originalException) {
                originalException.addSuppressed(statusException);
            }
        }
    }
    
    public boolean isPaymentSuccess(Long orderId) {
    	
    	List<PaymentResponse> responses=paymentClient.getPaymentsByOrderId(orderId);
    	
    	
    	if(responses==null) {
    		throw new IllegalSaslStateException("order not found");
    	}
    	
    	return responses.stream().anyMatch(payment -> "SUCCESS".equals(payment.getStatus()));
    }
    
    
    public void reconcilePaymentStatus(Long orderId) {
    	
    	OrderSaga saga=sagaRepository.findByOrderId(orderId).orElseThrow(()->
    	new IllegalSaslStateException("saga not found for order : " +  orderId));
    	
    	
    	if(saga.getStatus()!=SagaStatus.PAYMENT_PENDING && saga.getStatus() !=SagaStatus.INVENTORY_RESERVED) {
    		return;
    	}
    	
    	
    	if(isPaymentSuccess(orderId)) {
    		updateSagaStatus(orderId,SagaStatus.PAYMENT_SUCCESS);
    	}
    }
    
     
	
	
	
}
