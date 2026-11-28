package com.quickbite.inventory.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quickbite.inventory.entity.Inventory;

public interface InventoryRepository extends JpaRepository<Inventory,Long> {

	//check the particular item is there or not using menuitem id
	Optional<Inventory> findByRestaurantIdAndMenuItemId(Long restaurantId,Long menuItemId);
	
	//check food exist in inventory or not
	boolean existsByRestaurantIdAndMenuItemId(Long restaurantId,Long menuItemId);
	
	List<Inventory> findAllByRestaurantId(Long restaurantId);
	
	//atomic operations       
	//while making reservation we update availablequantity = availablequantity - passedquantity
	//and reservedQuantity will increase 
	@Modifying
	@Query("UPDATE Inventory i SET " + 
	"i.availableQuantity = i.availableQuantity - :quantity, " + 
    "i.reservedQuantity = i.reservedQuantity + :quantity, " +
	"i.updatedAt = :updatedAt " +
    "WHERE i.restaurantId= :restaurantId " +
	"AND i.menuItemId= :menuItemId " + 
    "AND i.availableQuantity >= :quantity")
	int reserveStock(@Param("restaurantId") Long restaurantId,@Param("menuItemId") Long menuItemId,@Param("quantity") Integer quantity,@Param("updatedAt") LocalDateTime updatedAt);
	
	
	
	
	
	
	//after payment success need to decrease the reservedquantity and 
	//and make sure reservedquantity >= quantity
	
	@Modifying
	@Query("UPDATE Inventory i SET " +
	"i.reservedQuantity= i.reservedQuantity - :quantity, " +
	"i.updatedAt = :updatedAt " +
	 "WHERE i.restaurantId= :restaurantId " +
	 "AND i.menuItemId= :menuItemId " + 
	 "AND i.reservedQuantity >= :quantity")
	int confirmReservedStock(@Param("restaurantId") Long restaurantId,@Param("menuItemId") Long menuItemId,@Param("quantity") Integer quantity,@Param("updatedAt") LocalDateTime updatedAt);
	
	
	//if payment failed we need to revert back 
	//need to restore reserevd data
	@Modifying
	@Query("UPDATE Inventory i SET " +
    "i.availableQuantity= i.availableQuantity + :quantity, " +
    "i.reservedQuantity= i.reservedQuantity - :quantity, " +
    "i.updatedAt = :updatedAt " +
    "WHERE i.restaurantId= :restaurantId " +
	 "AND i.menuItemId= :menuItemId " + 
	 "AND i.reservedQuantity >= :quantity")
	int releaseReservedStock(@Param("restaurantId") Long restaurantId,@Param("menuItemId") Long menuItemId,@Param("quantity") Integer quantity,@Param("updatedAt") LocalDateTime updatedAt);
	
	
	
	
	@Modifying
	@Query("UPDATE Inventory i SET " +
    "i.availableQuantity= i.availableQuantity + :quantity, " +
    "i.updatedAt = :updatedAt " +
    "WHERE i.restaurantId= :restaurantId " +
	 "AND i.menuItemId= :menuItemId " 
			)
	int restoreConfirmedStock(@Param("restaurantId") Long restaurantId,@Param("menuItemId") Long menuItemId,@Param("quantity") Integer quantity,@Param("updatedAt") LocalDateTime updatedAt);
	
}
