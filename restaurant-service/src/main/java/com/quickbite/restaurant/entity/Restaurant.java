package com.quickbite.restaurant.entity;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.quickbite.restaurant.entity.FoodType;
@Entity
@Table(name="restaurants")
public class Restaurant {



	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@NotBlank(message = "Restaurant name required")
	@Size(max = 100, message = "name cannot exceed 100 characters")
	private String name;
	
	@NotBlank(message = "address is required")
	private String address;
	
	private String discription;
	
	private boolean available=true;
	
	@Enumerated(EnumType.STRING)
	@Column(nullable = true)
	private FoodType foodType;
	
	private String category;
	
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	@Column(name ="image_object_path")
	private String imageObjectPath;
	
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	@Column(name="owner_id")
	private Long ownerId;

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
	}

	public String getImageObjectPath() {
		return imageObjectPath;
	}

	public void setImageObjectPath(String imageObjectPath) {
		this.imageObjectPath = imageObjectPath;
	}

	public String getCategory() {
		return category;
	}
	
	public FoodType getFoodType() {
		return foodType;
	}

	public void setFoodType(FoodType foodType) {
		this.foodType = foodType;
	}

	public void setCategory(String category) {
		this.category = category;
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

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public String getDiscription() {
		return discription;
	}

	public void setDiscription(String discription) {
		this.discription = discription;
	}

	public boolean isAvailable() {
		return available;
	}

	public void setAvailable(boolean available) {
		this.available = available;
	}
	
	
	
}
