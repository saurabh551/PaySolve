package com.paymentbackend.dashboard.controller;

import com.paymentbackend.dashboard.service.AnalyticsService;
import com.paymentbackend.dashboard.service.AuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final AuditService auditService;

    public AnalyticsController(AnalyticsService analyticsService,
                               AuditService auditService) {
        this.analyticsService = analyticsService;
        this.auditService = auditService;
    }

    @PreAuthorize("hasRole('SUPERVISOR') or hasRole('ADMIN')")
    @GetMapping("/analytics/summary")
    public Map<String, Object> getSummary() {
        auditService.log("VIEW_ANALYTICS_SUMMARY", "supervisor");
        return analyticsService.getAnalyticsSummary();
    }
}
