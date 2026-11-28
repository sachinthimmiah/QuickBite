package com.quickbite.restaurant.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quickbite.restaurant.entity.FoodType;
import com.quickbite.restaurant.entity.Restaurant;

public interface RestaurantRepository extends JpaRepository<Restaurant,Long> {

	List<Restaurant> findByCategoryIgnoreCase(String category);
	
	List<Restaurant> findByNameContainingIgnoreCase(String name);
	
	List<Restaurant> findByAvailable(boolean available);
	
	Page<Restaurant> findByAvailableAndCategoryContainingIgnoreCase(
	        boolean available, String category, Pageable pageable);
	
	List<Restaurant> findByFoodType(FoodType foodType);
	
	 
	@Query("""
	        SELECT r FROM Restaurant r
	        WHERE r.available = true
	        AND (CAST(:name AS string) IS NULL
	            OR LOWER(r.name) LIKE
	            LOWER(CONCAT('%', CAST(:name AS string), '%')))
	        AND (:foodType IS NULL OR r.foodType = :foodType)
	        AND (CAST(:category AS string) IS NULL
	            OR LOWER(r.category) = LOWER(CAST(:category AS string)))
	        """)
	Page<Restaurant> findRestaurantsWithFilters(
	        @Param("name") String name,
	        @Param("foodType") FoodType foodType,
	        @Param("category") String category,
	        Pageable pageable);
}
