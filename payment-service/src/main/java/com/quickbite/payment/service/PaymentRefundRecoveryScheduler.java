package com.quickbite.payment.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.quickbite.payment.entity.PaymentRefund;
import com.quickbite.payment.entity.RefundStatus;
import com.quickbite.payment.repository.PaymentRefundRepository;

@Component
public class PaymentRefundRecoveryScheduler {

    private final PaymentRefundRepository refundRepository;
    private final PaymentRefundReconciliationService reconciliationService;

    public PaymentRefundRecoveryScheduler(
            PaymentRefundRepository refundRepository,
            PaymentRefundReconciliationService reconciliationService) {

        this.refundRepository = refundRepository;
        this.reconciliationService = reconciliationService;
    }

    @Scheduled(fixedDelay = 30000, initialDelay = 30000)
    public void recoverProcessingRefunds() {

        LocalDateTime cutoff =
                LocalDateTime.now().minusMinutes(2);

        List<PaymentRefund> refunds =
                refundRepository.findByStatusAndUpdatedAtBefore(
                        RefundStatus.PROCESSING,
                        cutoff);

        for (PaymentRefund refund : refunds) {

            try {

                reconciliationService.reconcileRefund(refund.getId());

            } catch (Exception e) {

                System.err.println(
                        "Refund recovery failed for refund "
                                + refund.getId()
                                + ": "
                                + e.getMessage());
            }
        }
    }
}