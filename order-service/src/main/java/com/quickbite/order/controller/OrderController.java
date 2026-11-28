package com.quickbite.order.controller;

import java.util.List;

import org.antlr.v4.runtime.atn.OrderedATNConfigSet;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.service.annotation.PutExchange;

import com.quickbite.order.dto.OrderRequest;
import com.quickbite.order.dto.OrderResponse;
import com.quickbite.order.dto.UpdateOrderStatusRequest;
import com.quickbite.order.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

	private OrderService orderService;

	public OrderController(OrderService orderService) {
		super();
		this.orderService = orderService;
	}
	
	
	@PostMapping
	public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody OrderRequest orderRequest) {
		
		
		OrderResponse response=orderService.placeOrder(orderRequest);
		
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}
	
	@GetMapping("/user/{userId}")
	public ResponseEntity<List<OrderResponse>> getOrdersByUserId(@PathVariable Long userId){
		
		return ResponseEntity.ok(orderService.getOrdersByUserId(userId));
	}
	
	@PutMapping("/{orderId}/cancel")
	public ResponseEntity<OrderResponse> cancelOrder(@PathVariable Long orderId){
		return ResponseEntity.ok(orderService.cancelOrder(orderId));
	}
	
	@PutMapping("/{orderId}/status")
	public ResponseEntity<OrderResponse> updateOrderStatus(@PathVariable Long orderId,@Valid @RequestBody UpdateOrderStatusRequest request){
		
		return ResponseEntity.ok(orderService.updateOrderStatus(orderId,request.getOrderStatus()));
		
	}
	
	@GetMapping("/{orderId}")
	public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long orderId){
		return ResponseEntity.ok(orderService.getOrderById(orderId));
	}
	
	@PutMapping("/{orderId}/confirm-payment")
	public ResponseEntity<OrderResponse> confirmOrderAfterPayment(@PathVariable Long orderId,@RequestHeader("X-Internal-Api-Key") String apikey){
		return ResponseEntity.ok(orderService.confirmOrderAfterPayment(orderId));
	}
	
	@GetMapping("/restaurant/{restaurantId}")
	public ResponseEntity<List<OrderResponse>>
	        getOrdersByRestaurantId(
	                @PathVariable Long restaurantId) {

	    return ResponseEntity.ok(
	            orderService.getOrdersByRestaurantId(
	                    restaurantId));
	}
	
	@GetMapping("/admin/all")
	public ResponseEntity<List<OrderResponse>> getAllOrders() {

	    return ResponseEntity.ok(
	            orderService.getAllOrders());
	}
}
