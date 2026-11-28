package com.quickbite.inventory.dto;

import java.time.LocalDateTime;

public class InventoryResponse {

	 private Long id;
	 
	 private Long restaurantId;
	 
	 private Long menuItemId;
	 
	 private Integer availableQuantity;
	 
	 private Integer reservedQuantity;
	 
	 private LocalDateTime createdAt;
	 
	 private LocalDateTime updatedAt;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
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

	public Integer getAvailableQuantity() {
		return availableQuantity;
	}

	public void setAvailableQuantity(Integer availableQuantity) {
		this.availableQuantity = availableQuantity;
	}

	public Integer getReservedQuantity() {
		return reservedQuantity;
	}

	public void setReservedQuantity(Integer reservedQuantity) {
		this.reservedQuantity = reservedQuantity;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public InventoryResponse(Long id, Long restaurantId, Long menuItemId, Integer availableQuantity,
			Integer reservedQuantity, LocalDateTime createdAt, LocalDateTime updatedAt) {
		super();
		this.id = id;
		this.restaurantId = restaurantId;
		this.menuItemId = menuItemId;
		this.availableQuantity = availableQuantity;
		this.reservedQuantity = reservedQuantity;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public InventoryResponse() {
		// TODO Auto-generated constructor stub
	}
	 
	 
}
