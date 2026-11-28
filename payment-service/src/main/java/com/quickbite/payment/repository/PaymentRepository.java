package com.quickbite.payment.repository;

 
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.payment.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	//one order can contains multiple payment attempt failed or success
	List<Payment> findAllByOrderId(Long orderId);
	
	Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
	
	
	Optional<Payment> findByRazorpayPaymentId(String razorpayPaymentId);
	
	List<Payment> findAllByOrderByCreatedAtDesc();
}
