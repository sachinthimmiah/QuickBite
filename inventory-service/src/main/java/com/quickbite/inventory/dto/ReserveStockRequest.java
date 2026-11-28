package com.quickbite.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class ReserveStockRequest {

	
	@NotNull(message = "orderid required")
	private Long orderId;
	
	@NotNull(message = "restaurantId required")
	private Long restaurantId;
	
	@NotNull(message = "menuItemId required")
	private Long menuItemId;
	
	@NotNull(message = "quantity is  required")
	@Min(value = 1,message = "quantity must greater then zero")
	private Integer quantity;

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
