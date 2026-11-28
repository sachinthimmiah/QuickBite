package com.quickbite.payment.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.payment.dto.AdminRefundResponse;
import com.quickbite.payment.service.PaymentRefundService;

@RestController
@RequestMapping("/api/payments/admin/refunds")
public class AdminRefundController {

    private final PaymentRefundService refundService;

    public AdminRefundController(
            PaymentRefundService refundService) {

        this.refundService = refundService;
    }

    @GetMapping
    public ResponseEntity<List<AdminRefundResponse>>
            getAllRefunds() {

        return ResponseEntity.ok(
                refundService.getAllRefunds());
    }
}