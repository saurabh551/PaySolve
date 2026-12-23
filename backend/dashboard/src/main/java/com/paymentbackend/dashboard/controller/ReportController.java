package com.paymentbackend.dashboard.controller;

import com.paymentbackend.dashboard.entity.Transaction;
import com.paymentbackend.dashboard.service.AuditService;
import com.paymentbackend.dashboard.service.ReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ReportController {

    private final ReportService reportService;
    private final AuditService auditService;

    public ReportController(ReportService reportService,
                            AuditService auditService) {
        this.reportService = reportService;
        this.auditService = auditService;
    }

    @PreAuthorize("hasRole('SUPERVISOR') or hasRole('ADMIN')")
    @GetMapping("/reports/daily")
    public ResponseEntity<String> dailyReport() {
        auditService.log("DOWNLOAD_DAILY_REPORT", "supervisor");
        return buildCsv(reportService.getDailyReport(), "daily-report.csv");
    }

    @PreAuthorize("hasRole('SUPERVISOR') or hasRole('ADMIN')")
    @GetMapping("/reports/weekly")
    public ResponseEntity<String> weeklyReport() {
        auditService.log("DOWNLOAD_WEEKLY_REPORT", "supervisor");
        return buildCsv(reportService.getWeeklyReport(), "weekly-report.csv");
    }

    @PreAuthorize("hasRole('SUPERVISOR') or hasRole('ADMIN')")
    @GetMapping("/reports/monthly")
    public ResponseEntity<String> monthlyReport() {
        auditService.log("DOWNLOAD_MONTHLY_REPORT", "supervisor");
        return buildCsv(reportService.getMonthlyReport(), "monthly-report.csv");
    }

    private ResponseEntity<String> buildCsv(List<Transaction> transactions, String filename) {
        StringBuilder csv = new StringBuilder();
        csv.append("ID,Amount,Status,Email,Merchant,PaymentMethod,CreatedAt\n");

        for (Transaction t : transactions) {
            csv.append(t.getId()).append(",")
               .append(t.getAmount()).append(",")
               .append(t.getStatus()).append(",")
               .append(t.getCustomerEmail()).append(",")
               .append(t.getMerchant()).append(",")
               .append(t.getPaymentMethod()).append(",")
               .append(t.getCreatedAt()).append("\n");
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=" + filename)
                .contentType(MediaType.TEXT_PLAIN)
                .body(csv.toString());
    }
}
