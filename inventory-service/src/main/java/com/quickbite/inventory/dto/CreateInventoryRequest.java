package com.quickbite.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class CreateInventoryRequest {

	
	  @NotNull(message = "Restaurant ID required")
	  private Long restaurantId;

	  @NotNull(message = "Menu item ID  required")
	  private Long menuItemId;

	  @NotNull(message = "Available quantity is required")
	  @Min(value = 0, message = "Available quantity cannot be negative")
	  private Integer availableQuantity;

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

	public Integer getAvailableQuantity() {
		return availableQuantity;
	}

	public void setAvailableQuantity(Integer availableQuantity) {
		this.availableQuantity = availableQuantity;
	}
}
