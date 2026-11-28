package com.quickbite.order.entity;

public record PaymentSucceededEvent( Long paymentId,
        Long orderId) {

}
