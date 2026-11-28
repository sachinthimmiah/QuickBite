package com.quickbite.order.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quickbite.order.entity.Order;
import com.quickbite.order.entity.OrderStatus;

import jakarta.persistence.LockModeType;

public interface OrderRepository extends JpaRepository<Order, Long> {

	List<Order> findByUserId(Long userId);
	
	
	@Modifying
	@Query("UPDATE Order o SET o.orderStatus = :newStatus, o.updatedAt = CURRENT_TIMESTAMP WHERE o.id =:orderId AND o.orderStatus = :expectedStatus")
	int updateOrderStatusIfPending(@Param("orderId") Long orderId,@Param("expectedStatus") OrderStatus expectedStatus,@Param("newStatus") OrderStatus newStatus);
	
	//to retrive order with associated data in one go using entitygraph
	@EntityGraph(attributePaths = "orderItems")
	Optional<Order> findWithItemsById(Long id);
	
	@Modifying(clearAutomatically = true,flushAutomatically = true)
	@Query("""
	    UPDATE Order o
	    SET o.orderStatus = :cancelledStatus,
	        o.updatedAt = CURRENT_TIMESTAMP
	    WHERE o.id = :orderId
	      AND o.orderStatus IN :allowedStatuses
	    """)
	int cancelOrderIfAllowed(
	        @Param("orderId") Long orderId,
	        @Param("allowedStatuses") List<OrderStatus> allowedStatuses,
	        @Param("cancelledStatus") OrderStatus cancelledStatus
	);
	
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
	    UPDATE Order o
	    SET o.orderStatus = :newStatus,
	        o.updatedAt = :updatedAt
	    WHERE o.id = :orderId
	      AND o.orderStatus = :expectedStatus
	    """)
	int updateOrderStatusIfCurrent(
	        @Param("orderId") Long orderId,
	        @Param("expectedStatus") OrderStatus expectedStatus,
	        @Param("newStatus") OrderStatus newStatus,
	        @Param("updatedAt") LocalDateTime updatedAt
	);
	
	//preventing two threads access at same time 
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT o FROM Order o WHERE o.id= :orderId")
	Optional<Order> findByIdForUpdate(@Param("orderId") Long orderId);
	
	List<Order> findByOrderStatusInAndUpdatedAtBefore(
	        List<OrderStatus> statuses,
	        LocalDateTime cutoff);
	
	
	@EntityGraph(attributePaths = "orderItems")
	List<Order> findByRestaurantIdOrderByCreatedAtDesc(
	        Long restaurantId);
	
	@EntityGraph(attributePaths = "orderItems")
	List<Order> findAllByOrderByCreatedAtDesc();
	 
}
