package com.quickbite.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.order.entity.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem,Long> {

}
