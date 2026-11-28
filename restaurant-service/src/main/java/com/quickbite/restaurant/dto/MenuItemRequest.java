package com.quickbite.restaurant.dto;

import java.math.BigDecimal;

import com.quickbite.restaurant.entity.FoodType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class MenuItemRequest {

	
	 @NotBlank(message = "Food item name is required")
	 private String name;

	 @NotNull(message = "Price is required")
	 @DecimalMin(value = "0.01", message = "Price must be greater than zero")
	 private BigDecimal price;

	 private boolean available = true;
	 
	 private FoodType foodType;

	public FoodType getFoodType() {
		return foodType;
	}

	public void setFoodType(FoodType foodType) {
		this.foodType = foodType;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
	}

	public boolean isAvailable() {
		return available;
	}

	public void setAvailable(boolean available) {
		this.available = available;
	}
	 
	 
}
