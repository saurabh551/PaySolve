package com.paymentbackend.dashboard.service;

import com.paymentbackend.dashboard.entity.Refund;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RefundService {

    // Create refund (mock)
    public Refund createRefund(Long transactionId) {
        Refund refund = new Refund();
        refund.setId(1L); // mock ID
        refund.setTransactionId(transactionId);
        refund.setStatus("INITIATED");
        return refund;
    }

    // Mock refund list ( for analytics)
    private List<Refund> mockRefunds() {
        List<Refund> list = new ArrayList<>();

        Refund r1 = new Refund();
        r1.setId(1L);
        r1.setTransactionId(1L);
        r1.setStatus("INITIATED");

        Refund r2 = new Refund();
        r2.setId(2L);
        r2.setTransactionId(2L);
        r2.setStatus("COMPLETED");

        list.add(r1);
        list.add(r2);

        return list;
    }

    // Used by AnalyticsService
    public List<Refund> getAllRefunds() {
        return mockRefunds();
    }
}
