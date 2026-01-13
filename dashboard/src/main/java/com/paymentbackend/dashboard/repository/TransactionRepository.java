package com.paymentbackend.dashboard.repository;

import com.paymentbackend.dashboard.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByStatusIgnoreCase(String status);

    List<Transaction> findByCustomerEmailIgnoreCase(String email);
}
