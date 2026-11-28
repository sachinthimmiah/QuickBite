package com.quickbite.restaurant.entity;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name="menu_items")
public class MenuItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@NotBlank(message = "food item name is required")
	private String name;
	
	@NotNull(message = "price is required")
	@DecimalMin(value = "0.01",message = "price must be greater then zero")
	@Column(nullable = false,precision = 10,scale = 2)
	private BigDecimal price;
	
	
	private boolean available=true;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name="restaurant_id",nullable = false)
	private Restaurant restaurant;
	
	
	@Enumerated(EnumType.STRING)
	@Column(nullable = true)
	private FoodType foodType;
	
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	@Column(name ="image_object_path")
	private String imageObjectPath;

	public String getImageObjectPath() {
		return imageObjectPath;
	}

	public void setImageObjectPath(String imageObjectPath) {
		this.imageObjectPath = imageObjectPath;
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

	public Restaurant getRestaurant() {
		return restaurant;
	}

	public void setRestaurant(Restaurant restaurant) {
		this.restaurant = restaurant;
	}
	
}
