package com.paymentbackend.dashboard.controller;

import com.paymentbackend.dashboard.entity.Chargeback;
import com.paymentbackend.dashboard.service.AuditService;
import com.paymentbackend.dashboard.service.ChargebackService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ChargebackController {

    private final ChargebackService chargebackService;
    private final AuditService auditService;

    public ChargebackController(ChargebackService chargebackService,
                                 AuditService auditService) {
        this.chargebackService = chargebackService;
        this.auditService = auditService;
    }

    @PreAuthorize("hasRole('SUPERVISOR') or hasRole('ADMIN')")
    @GetMapping("/chargebacks")
    public List<Chargeback> getChargebacks() {
        auditService.log("VIEW_CHARGEBACKS", "supervisor");
        return chargebackService.getAllChargebacks();
    }
}
