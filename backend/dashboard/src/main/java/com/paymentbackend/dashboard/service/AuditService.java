package com.paymentbackend.dashboard.service;

import org.springframework.stereotype.Service;

@Service
public class AuditService {

    public void log(String action, String username) {
        //console
        System.out.println("AUDIT LOG -> Action: " + action + ", User: " + username);
    }
}
