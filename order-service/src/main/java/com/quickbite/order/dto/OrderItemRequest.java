package com.quickbite.order.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class OrderItemRequest {

	@NotNull(message = "menu item id is required")
	private Long menuItemId;  //rep item id or food item id 
	
	@NotNull(message = "quantity is required")
	@Positive(message = "quantity must be greater then 0")
	private Integer quantity; // food item quantity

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
