package com.quickbite.restaurant.dto;

import java.math.BigDecimal;

import com.quickbite.restaurant.entity.FoodType;

public class MenuItemResponse {

	
	 private Long id;
	 
	 private String name;
	 
	 private BigDecimal price;
	 
	 private boolean available;
	 
	 private Long restaurantId;
	 
	 private FoodType foodType;
	 
	 private String imageUrl;
	 

	public String getImageUrl() {
		return imageUrl;
	}

	public void setImageUrl(String imageUrl) {
		this.imageUrl = imageUrl;
	}

	public FoodType getFoodType() {
		return foodType;
	}

	public void setFoodType(FoodType foodType) {
		this.foodType = foodType;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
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

	public Long getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(Long restaurantId) {
		this.restaurantId = restaurantId;
	}
	 
	 
}
