package com.paysolve.dashboard.controller;

import com.paysolve.dashboard.entity.Refund;
import com.paysolve.dashboard.service.AuditService;
import com.paysolve.dashboard.service.RefundService;
import org.springframework.security.access.prepost.PreAuthorize;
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

    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    @PostMapping("/refunds/{transactionId}")
    public Refund createRefund(@PathVariable Long transactionId) {
        auditService.log("CREATE_REFUND_" + transactionId, "supervisor");
        return refundService.createRefund(transactionId);
    }
}
