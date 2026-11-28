package com.quickbite.order.dto;

import jakarta.validation.constraints.NotNull;

public class ReserveStockRequest {

	 @NotNull(message = "orderId Id is required")
	 private Long orderId;
	 
	 @NotNull(message = "restaurant Id is required")
	 private Long restaurantId;
	 
	 @NotNull(message = "menuItemId is required")
	 private Long menuItemId;
	 
	 @NotNull(message = "quantity is required")
     private Integer quantity;
	 public ReserveStockRequest(Long orderId, Long restaurantId, Long menuItemId, Integer quantity) {
		 
		 this.orderId=orderId;
		 this.restaurantId=restaurantId;
		 this.menuItemId=menuItemId;
		 this.quantity=quantity;
		 
	}

	public Long getOrderId() {
		return orderId;
	}

	public void setOrderId(Long orderId) {
		this.orderId = orderId;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(Long restaurantId) {
		this.restaurantId = restaurantId;
	}

	public Long getMenuItemId() {
		return menuItemId;
	}

	public void setMenuItemId(Long menuItemId) {
		this.menuItemId = menuItemId;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}


}
