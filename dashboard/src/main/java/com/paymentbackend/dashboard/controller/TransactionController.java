package com.paymentbackend.dashboard.controller;

import com.paymentbackend.dashboard.entity.Transaction;
import com.paymentbackend.dashboard.service.AuditService;
import com.paymentbackend.dashboard.service.TransactionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
public class TransactionController {

    private final TransactionService transactionService;
    private final AuditService auditService;

    public TransactionController(TransactionService transactionService,
                                 AuditService auditService) {
        this.transactionService = transactionService;
        this.auditService = auditService;
    }

    // ✅ Get all transactions OR apply filters
    @GetMapping("/transactions")
    public List<Transaction> getTransactions(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String paymentMethod,
            @RequestParam(required = false) String merchant,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to
    ) {

        //  Date range filter
        if (from != null && to != null) {
            auditService.log("FILTER_BY_DATE_RANGE", "agent");
            return transactionService.getByDateRange(from, to);
        }

        //  Payment method filter
        if (paymentMethod != null) {
            auditService.log("FILTER_BY_PAYMENT_METHOD", "agent");
            return transactionService.getByPaymentMethod(paymentMethod);
        }

        //  Email filter
        if (email != null) {
            auditService.log("SEARCH_BY_EMAIL", "agent");
            return transactionService.getByCustomerEmail(email);
        }

        //  Status filter
        if (status != null) {
            auditService.log("FILTER_BY_STATUS", "agent");
            return transactionService.getByStatus(status);
        }

        // filter merchant
        if (merchant != null) {
            auditService.log("FILTER_BY_MERCHANT", "agent");
            return transactionService.getByMerchant(merchant);
        }

        auditService.log("VIEW_ALL_TRANSACTIONS", "agent");
        return transactionService.getAllTransactions();
    }

    // View transaction by ID
    @GetMapping("/transactions/{id}")
    public Transaction getTransactionById(@PathVariable Long id) {
        auditService.log("VIEW_TRANSACTION_" + id, "agent");
        return transactionService.getById(id);
    }
    
    
}
