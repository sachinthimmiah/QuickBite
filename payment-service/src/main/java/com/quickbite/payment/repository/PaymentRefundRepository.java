package com.quickbite.payment.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quickbite.payment.entity.PaymentRefund;
import com.quickbite.payment.entity.RefundStatus;

public interface PaymentRefundRepository extends JpaRepository<PaymentRefund,Long> {

	
	Optional<PaymentRefund> findByPaymentId(Long paymentId);
	
	Optional<PaymentRefund> findByRefundRequestId(String refundRequestId);
	
	Optional<PaymentRefund> findByRazorpayRefundId(String razorpayRefundId);
	
	
	
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("UPDATE PaymentRefund r SET r.status = :newStatus , r.updatedAt = CURRENT_TIMESTAMP , r.version = r.version +1 WHERE r.id = :refundId AND r.status =:expectedStatus")
	int claimRefundForProcessing(@Param("refundId") Long refundId,
	        @Param("expectedStatus") RefundStatus expectedStatus,
	        @Param("newStatus") RefundStatus newStatus);
	
	List<PaymentRefund> findByStatusAndUpdatedAtBefore(
	        RefundStatus status,
	        LocalDateTime cutoff);
	
	List<PaymentRefund> findAllByOrderByCreatedAtDesc();
}
