package com.npst.dashboard.controller;

import com.npst.dashboard.entity.Refund;
import com.npst.dashboard.service.AuditService;
import com.npst.dashboard.service.RefundService;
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
