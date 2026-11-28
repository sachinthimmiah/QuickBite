package com.quickbite.restaurant.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.restaurant.entity.FoodType;
import com.quickbite.restaurant.entity.MenuItem;

public interface MenuItemRepository extends JpaRepository<MenuItem,Long> {

	
	//returns all items of restaurant 
	List<MenuItem>  findByRestaurantId(Long restaurantId);
	
	//returns items that are availble
	List<MenuItem> findByRestaurantIdAndAvailable(Long restaurantId,boolean available);
	
	List<MenuItem> findByNameContainingIgnoreCase(String name);
	
	List<MenuItem> findByFoodTypeAndAvailable(
	        FoodType foodType, boolean available);
	
	List<MenuItem> findByRestaurantIdAndFoodTypeAndAvailable(Long restaurantId,
	        FoodType foodType, boolean available);
	
	
	List<MenuItem> findByPriceBetween(BigDecimal minprice,BigDecimal maxprice);
	
}

