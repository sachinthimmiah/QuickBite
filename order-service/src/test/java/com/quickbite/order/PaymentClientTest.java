package com.quickbite.order;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.quickbite.order.dto.PaymentResponse;
import com.quickbite.order.service.PaymentClient;

@SpringBootTest(properties = "quickbite.internal.api-key=test-key")
public class PaymentClientTest {

    @Autowired
    private PaymentClient paymentClient;

    @Test
    void testGetPaymentsByOrderId() {

        List<PaymentResponse> payments =
                paymentClient.getPaymentsByOrderId(36L);

        assertFalse(payments.isEmpty());

        assertEquals(36L, payments.get(0).getOrderId());
        assertEquals("SUCCESS", payments.get(0).getStatus());

        System.out.println("Payment status: " + payments.get(0).getStatus());
    }
}