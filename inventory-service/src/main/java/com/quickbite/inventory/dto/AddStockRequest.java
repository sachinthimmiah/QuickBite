package com.quickbite.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class AddStockRequest {

	  @NotNull(message = " quantity is required")
	  @Min(value = 1, message = " quantity cannot be must be greater then zero")
	  private Integer quantity;

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	 
	  
	  
}
