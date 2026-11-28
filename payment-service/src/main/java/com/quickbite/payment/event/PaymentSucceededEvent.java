package com.quickbite.payment.event;

public record PaymentSucceededEvent( Long paymentId,
        Long orderId) {

}
