package com.quickbite.order.service;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.quickbite.order.dto.PaymentResponse;

@Service
public class PaymentClient {

    private final RestClient paymentRestClient;

    public PaymentClient(
            @Qualifier("paymentRestClient") RestClient paymentRestClient) {

        this.paymentRestClient = paymentRestClient;
    }

    public List<PaymentResponse> getPaymentsByOrderId(Long orderId) {

        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException("Invalid order ID");
        }

        try {

            PaymentResponse[] payments = paymentRestClient.get()
                    .uri("/api/payments/order/{orderId}", orderId)
                    .retrieve()
                    .body(PaymentResponse[].class);

            if (payments == null) {
                throw new IllegalStateException(
                        "Empty response from Payment Service for order: " + orderId);
            }

            for (PaymentResponse payment : payments) {

                if (payment == null) {
                    throw new IllegalStateException(
                            "Invalid payment response for order: " + orderId);
                }

                if (payment.getId() == null || payment.getId() <= 0) {
                    throw new IllegalStateException(
                            "Invalid payment ID for order: " + orderId);
                }

                if (!orderId.equals(payment.getOrderId())) {
                    throw new IllegalStateException(
                            "Payment order ID mismatch for order: " + orderId);
                }

                if (payment.getStatus() == null
                        || !List.of(
                                "CREATED",
                                "PENDING",
                                "SUCCESS",
                                "FAILED",
                                "REFUNDED"
                        ).contains(payment.getStatus())) {

                    throw new IllegalStateException(
                            "Invalid payment status for payment: " + payment.getId());
                }

                System.out.println("Payment ID: " + payment.getId());
                System.out.println("Order ID: " + payment.getOrderId());
                System.out.println("Status: " + payment.getStatus());
            }

            return Arrays.asList(payments);

        } catch (RestClientException ex) {

            throw new RestClientException(
                    "Unable to communicate with Payment Service for order: " + orderId,
                    ex);
        }
    }

    public String refundPayment(Long paymentId) {

        if (paymentId == null || paymentId <= 0) {
            throw new IllegalArgumentException("Invalid payment ID for refund");
        }

        String status = paymentRestClient.post()
                .uri("/api/payments/{paymentId}/refund", paymentId)
                .retrieve()
                .body(String.class);

        if (status == null || status.isBlank()) {
            throw new IllegalStateException(
                    "Empty refund response for payment: " + paymentId);
        }

        return status;
    }
}