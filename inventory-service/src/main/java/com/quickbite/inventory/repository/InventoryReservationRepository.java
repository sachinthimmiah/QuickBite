package com.quickbite.inventory.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quickbite.inventory.entity.InventoryReservation;
import com.quickbite.inventory.entity.ReservationStatus;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation,Long> {

	
	Optional<InventoryReservation> findByOrderIdAndRestaurantIdAndMenuItemId(Long orderId,Long restaurantId,Long menuItemId);
	
	
	//setting new status
	@Modifying
	@Query("UPDATE InventoryReservation i SET i.status= :newStatus WHERE i.id= :id AND i.status= :currentStatus")
	int updateReservationStatus(@Param("id") Long id,@Param("currentStatus") ReservationStatus currentStatus,@Param("newStatus") ReservationStatus newStatus);
	
	
	
}
