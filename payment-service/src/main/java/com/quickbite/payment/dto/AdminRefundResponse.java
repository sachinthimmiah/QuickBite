package com.quickbite.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.quickbite.payment.entity.RefundStatus;

public record AdminRefundResponse(

        Long id,

        Long paymentId,

        Long orderId,

        String refundRequestId,

        String razorpayRefundId,

        BigDecimal amount,

        RefundStatus status,

        String failureReason,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {
}