package com.quickbite.payment.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.quickbite.payment.entity.Payment;
import com.quickbite.payment.entity.PaymentOutboxEvent;
import com.quickbite.payment.repository.PaymentOutboxRepository;

@Service
public class PaymentOutboxService {

    private final PaymentOutboxRepository outboxRepository;

    public PaymentOutboxService(PaymentOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    public void savePaymentSuccessEvent(Payment payment) {

        PaymentOutboxEvent event = new PaymentOutboxEvent();

        event.setPaymentId(payment.getId());
        event.setOrderId(payment.getOrderId());
        event.setEventType("PAYMENT_SUCCESS");
        event.setStatus("PENDING");
        event.setCreatedAt(LocalDateTime.now());

        outboxRepository.save(event);
    }
}