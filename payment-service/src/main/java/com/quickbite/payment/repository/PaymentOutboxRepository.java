package com.quickbite.payment.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.payment.entity.PaymentOutboxEvent;

public interface PaymentOutboxRepository extends JpaRepository<PaymentOutboxEvent,Long> {

	
	List<PaymentOutboxEvent> findByStatusOrderByCreatedAtAsc(String status);
}
