package com.quickbite.notification.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.quickbite.notification.enums.OrderEventType;

import jakarta.validation.constraints.NotNull;


public class OrderEvent {

	 @NotNull(message = "orderId cannot be null")
	 private Long orderId;
	 
	 @NotNull(message = "userId cannot be null")
	 private Long userId;
	 
	 @NotNull(message = "restid cannot be null")
	 private Long restaurantId;
	 
	 @NotNull(message = "amount cannot be null")
	 private BigDecimal totalAmount;
	 
	 @NotNull(message = "order status cannot be null")
	 private String orderStatus;
	 
	 private LocalDateTime createdAt;
	 
	 public Long getOrderId() {
		return orderId;
	}

	public void setOrderId(Long orderId) {
		this.orderId = orderId;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(Long restaurantId) {
		this.restaurantId = restaurantId;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public void setTotalAmount(BigDecimal totalAmount) {
		this.totalAmount = totalAmount;
	}

	public String getOrderStatus() {
		return orderStatus;
	}

	public void setOrderStatus(String orderStatus) {
		this.orderStatus = orderStatus;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public OrderEventType getEventType() {
		return eventType;
	}

	public void setEventType(OrderEventType eventType) {
		this.eventType = eventType;
	}

	private OrderEventType eventType;
	 
}
