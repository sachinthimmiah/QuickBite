package com.quickbite.payment.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.quickbite.payment.entity.Payment;
import com.quickbite.payment.entity.PaymentRefund;
import com.quickbite.payment.entity.RefundStatus;
import com.quickbite.payment.repository.PaymentRepository;
import com.quickbite.payment.repository.PaymentRefundRepository;
import com.razorpay.RazorpayException;
import com.razorpay.Refund;

@Service
public class PaymentRefundReconciliationService {

    private final PaymentRefundRepository refundRepository;
    private final PaymentRefundService refundService;
    private final RazorpayService razorpayService;
    private final PaymentRepository paymentRepository;

    public PaymentRefundReconciliationService(
            PaymentRefundRepository refundRepository,
            PaymentRefundService refundService,
            RazorpayService razorpayService,
            PaymentRepository paymentRepository) {

        this.refundRepository = refundRepository;
        this.refundService = refundService;
        this.razorpayService = razorpayService;
        this.paymentRepository = paymentRepository;
    }

    public void reconcileRefund(Long refundId)
            throws RazorpayException {

        PaymentRefund refund = refundRepository.findById(refundId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Refund not found"));

        if (refund.getStatus() == RefundStatus.PROCESSED) {
            refundService.completeProcessedRefund(refundId);
            return;
        }

        if (refund.getStatus() != RefundStatus.PROCESSING) {
            throw new IllegalStateException(
                    "Refund cannot be reconciled in status: "
                            + refund.getStatus());
        }

        String razorpayRefundId = refund.getRazorpayRefundId();

        if (razorpayRefundId == null || razorpayRefundId.isBlank()) {

            Payment payment = paymentRepository
                    .findById(refund.getPaymentId())
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Original payment not found"));

            String razorpayPaymentId = payment.getRazorpayPaymentId();

            List<Refund> razorpayRefunds =
                    razorpayService.fetchRefundsByPaymentId(
                            razorpayPaymentId);

            Refund matchingRefund = null;

            for (Refund candidate : razorpayRefunds) {

                String receipt = candidate.get("receipt");

                if (refund.getRefundRequestId().equals(receipt)) {

                    if (matchingRefund != null) {
                        throw new IllegalStateException(
                                "Multiple Razorpay refunds match receipt: "
                                        + refund.getRefundRequestId());
                    }

                    matchingRefund = candidate;
                }
            }

            if (matchingRefund == null) {
                throw new IllegalStateException(
                        "No matching Razorpay refund found. "
                                + "Manual investigation required before retry.");
            }

            razorpayRefundId = matchingRefund.get("id");

            if (razorpayRefundId == null
                    || razorpayRefundId.isBlank()) {
                throw new IllegalStateException(
                        "Matching Razorpay refund has no ID");
            }

            String matchingStatus = matchingRefund.get("status");

            if ("processed".equalsIgnoreCase(matchingStatus)) {

                refundService.updateRefundAfterRazorpay(
                        refundId,
                        razorpayRefundId,
                        RefundStatus.PROCESSED);

                refundService.completeProcessedRefund(refundId);
                return;
            }

            if ("pending".equalsIgnoreCase(matchingStatus)
                    || "created".equalsIgnoreCase(matchingStatus)) {

                refundService.updateRefundAfterRazorpay(
                        refundId,
                        razorpayRefundId,
                        RefundStatus.PROCESSING);

                return;
            }

            throw new IllegalStateException(
                    "Refund requires investigation. Razorpay status: "
                            + matchingStatus);
        }

        Refund razorpayRefund =
                razorpayService.fetchRazorpayRefund(razorpayRefundId);

        String status = razorpayRefund.get("status");

        if ("processed".equalsIgnoreCase(status)) {

            refundService.updateRefundAfterRazorpay(
                    refundId,
                    razorpayRefundId,
                    RefundStatus.PROCESSED);

            refundService.completeProcessedRefund(refundId);

            System.out.println(
                    "Refund successfully reconciled: "
                            + razorpayRefundId);

        } else if ("pending".equalsIgnoreCase(status)
                || "created".equalsIgnoreCase(status)) {

            System.out.println(
                    "Refund is still processing: "
                            + razorpayRefundId);

        } else {

            throw new IllegalStateException(
                    "Refund requires investigation. Razorpay status: "
                            + status);
        }
    }
}