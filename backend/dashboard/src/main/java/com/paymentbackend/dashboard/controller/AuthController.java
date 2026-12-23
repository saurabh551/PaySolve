package com.paymentbackend.dashboard.controller;

import com.paymentbackend.dashboard.util.JwtUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

    @GetMapping("/token")
    public String generateToken(
            @RequestParam(defaultValue = "AGENT") String role
    ) {
        // Normalize role
        role = role.toUpperCase();

        // Allow only known roles (safety)
        if (!role.equals("AGENT") &&
            !role.equals("SUPERVISOR") &&
            !role.equals("ADMIN")) {
            throw new IllegalArgumentException("Invalid role");
        }

        return JwtUtil.generateToken("agent1", role);
    }
}
