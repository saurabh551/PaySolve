package com.paymentbackend.dashboard.controller;

import com.paymentbackend.dashboard.entity.Transaction;
import com.paymentbackend.dashboard.repository.TransactionRepository;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/reactive")
public class ReactiveTransactionController {

    private final TransactionRepository repository;

    public ReactiveTransactionController(TransactionRepository repository) {
        this.repository = repository;
    }

    // 🔥 WebFlux real-time stream
    @GetMapping(value = "/transactions/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<Transaction> streamTransactions() {

        List<Transaction> transactions = repository.findAll();

        return Flux.fromIterable(transactions)
                   .delayElements(Duration.ofSeconds(1));
    }
}
