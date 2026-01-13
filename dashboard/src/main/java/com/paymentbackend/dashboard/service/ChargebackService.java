package com.paymentbackend.dashboard.service;

import com.paymentbackend.dashboard.entity.Chargeback;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ChargebackService {

    public List<Chargeback> getAllChargebacks() {
        List<Chargeback> list = new ArrayList<>();

        Chargeback c1 = new Chargeback();
        c1.setId(1L);
        c1.setTransactionId(2L);
        c1.setReason("Unauthorized transaction");
        c1.setStatus("OPEN");
        c1.setCreatedAt(LocalDateTime.now().minusDays(2));

        Chargeback c2 = new Chargeback();
        c2.setId(2L);
        c2.setTransactionId(3L);
        c2.setReason("Duplicate charge");
        c2.setStatus("RESOLVED");
        c2.setCreatedAt(LocalDateTime.now().minusDays(1));

        list.add(c1);
        list.add(c2);

        return list;
    }
}
