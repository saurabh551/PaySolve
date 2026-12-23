package com.paymentbackend.dashboard.service;

import com.paymentbackend.dashboard.entity.Transaction;
import com.paymentbackend.dashboard.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository repository;

    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    // 1️Get all transactions
    public List<Transaction> getAllTransactions() {
        return repository.findAll();
    }

    // 2️Filter by status
    public List<Transaction> getByStatus(String status) {
        return repository.findByStatusIgnoreCase(status);
    }

    // 3️Search by customer email
    public List<Transaction> getByCustomerEmail(String email) {
        return repository.findByCustomerEmailIgnoreCase(email);
    }

    // 4️Get transaction by ID
    public Transaction getById(Long id) {
        return repository.findById(id).orElse(null);
    }

    // 5️ Date range filter
    public List<Transaction> getByDateRange(LocalDateTime from, LocalDateTime to) {
        return repository.findAll()
                .stream()
                .filter(t -> t.getCreatedAt() != null
                          && t.getCreatedAt().isAfter(from)
                          && t.getCreatedAt().isBefore(to))
                .toList();
    }

    // 6️Filter by payment method
    public List<Transaction> getByPaymentMethod(String paymentMethod) {
        return repository.findAll()
                .stream()
                .filter(t -> t.getPaymentMethod() != null
                          && t.getPaymentMethod().equalsIgnoreCase(paymentMethod))
                .toList();
    }

    // 7 Filter by merchant
    public List<Transaction> getByMerchant(String merchant) {
        return repository.findAll()
                .stream()
                .filter(t -> t.getMerchant() != null
                          && t.getMerchant().equalsIgnoreCase(merchant))
                .toList();
    }
}
