package com.paymentbackend.dashboard.service;

import com.paymentbackend.dashboard.entity.Transaction;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final TransactionService transactionService;

    public ReportService(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    public List<Transaction> getDailyReport() {
        LocalDateTime from = LocalDateTime.now().minusDays(1);
        return filterByDate(from);
    }

    public List<Transaction> getWeeklyReport() {
        LocalDateTime from = LocalDateTime.now().minusDays(7);
        return filterByDate(from);
    }

    public List<Transaction> getMonthlyReport() {
        LocalDateTime from = LocalDateTime.now().minusDays(30);
        return filterByDate(from);
    }

    private List<Transaction> filterByDate(LocalDateTime from) {
        return transactionService.getAllTransactions()
                .stream()
                .filter(t -> t.getCreatedAt().isAfter(from))
                .collect(Collectors.toList());
    }
}
