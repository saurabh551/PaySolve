package com.paymentbackend.dashboard.service;

import com.paymentbackend.dashboard.entity.Transaction;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {

    private final TransactionService transactionService;
    private final ChargebackService chargebackService;
    private final RefundService refundService;

    public AnalyticsService(TransactionService transactionService,
                            ChargebackService chargebackService,
                            RefundService refundService) {
        this.transactionService = transactionService;
        this.chargebackService = chargebackService;
        this.refundService = refundService;
    }

    public Map<String, Object> getAnalyticsSummary() {
        List<Transaction> transactions = transactionService.getAllTransactions();

        long successCount = transactions.stream()
                .filter(t -> "SUCCESS".equalsIgnoreCase(t.getStatus()))
                .count();

        long failureCount = transactions.stream()
                .filter(t -> "FAILED".equalsIgnoreCase(t.getStatus()))
                .count();

        long pendingCount = transactions.stream()
                .filter(t -> "PENDING".equalsIgnoreCase(t.getStatus()))
                .count();

        long refundCount = refundService.getAllRefunds().size();
        long chargebackCount = chargebackService.getAllChargebacks().size();

        Map<String, Object> response = new HashMap<>();
        response.put("successCount", successCount);
        response.put("failureCount", failureCount);
        response.put("pendingCount", pendingCount);
        response.put("refundCount", refundCount);
        response.put("chargebackCount", chargebackCount);

        return response;
    }
}
