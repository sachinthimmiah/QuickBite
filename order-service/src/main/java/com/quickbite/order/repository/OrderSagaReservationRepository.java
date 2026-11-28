package com.quickbite.order.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.order.entity.OrderSagaReservation;

public interface OrderSagaReservationRepository extends JpaRepository<OrderSagaReservation,Long> {

	List<OrderSagaReservation> findByOrderId(Long orderId);
}
