package com.springstarterkit.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.email.provider", havingValue = "console", matchIfMissing = true)
@Slf4j
public class ConsoleEmailService implements EmailService {

    @Override
    public void sendVerificationEmail(String to, String token) {
        log.info("=== EMAIL VERIFICATION ===");
        log.info("To: {}", to);
        log.info("Verification Link: http://localhost:8080/api/v1/auth/verify-email?token={}", token);
        log.info("==========================");
    }

    @Override
    public void sendPasswordResetEmail(String to, String token) {
        log.info("=== PASSWORD RESET ===");
        log.info("To: {}", to);
        log.info("Reset Link: http://localhost:3000/reset-password?token={}", token);
        log.info("======================");
    }

    @Override
    public void sendAccountLockedEmail(String to) {
        log.info("=== ACCOUNT LOCKED ===");
        log.info("To: {}", to);
        log.info("Your account has been locked due to too many failed login attempts.");
        log.info("======================");
    }
}
