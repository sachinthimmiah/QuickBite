package com.quickbite.order.repository;

 
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.order.entity.OrderSaga;
import com.quickbite.order.entity.SagaStatus;

public interface OrderSagaRepository extends JpaRepository<OrderSaga,Long> {

	
	Optional<OrderSaga> findByOrderId(Long orderId);
	
	
	List<OrderSaga>  findByStatusInAndCreatedAtBefore(List<SagaStatus> status,LocalDateTime cutoff);
}
