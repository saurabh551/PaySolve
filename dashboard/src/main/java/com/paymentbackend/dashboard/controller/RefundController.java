package com.paymentbackend.dashboard.controller;

import com.paymentbackend.dashboard.entity.Refund;
import com.paymentbackend.dashboard.service.AuditService;
import com.paymentbackend.dashboard.service.RefundService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RefundController {

    private final RefundService refundService;
    private final AuditService auditService;

    public RefundController(RefundService refundService,
                            AuditService auditService) {
        this.refundService = refundService;
        this.auditService = auditService;
    }

    @PostMapping("/refunds/{transactionId}")
    public Refund createRefund(@PathVariable Long transactionId) {
        auditService.log("CREATE_REFUND_" + transactionId, "supervisor");
        return refundService.createRefund(transactionId);
    }
}
