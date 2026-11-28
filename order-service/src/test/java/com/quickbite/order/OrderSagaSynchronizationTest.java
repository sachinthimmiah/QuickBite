package com.quickbite.order;

 
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.quickbite.order.entity.SagaStatus;
import com.quickbite.order.repository.OrderSagaRepository;
import com.quickbite.order.service.OrderService;

@SpringBootTest(properties = "quickbite.internal.api-key=test-key")
class OrderSagaSynchronizationTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderSagaRepository sagaRepository;

    @Test
    void testAlreadyConfirmedOrderSagaSynchronization() {

        Long orderId = 36L;

        orderService.confirmOrderAfterPayment(orderId);

        var saga = sagaRepository.findByOrderId(orderId)
                .orElseThrow();

        assertEquals(SagaStatus.COMPLETED, saga.getStatus());
    }
}