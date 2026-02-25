package com.springstarterkit.auth.service;

import com.springstarterkit.auth.entity.LoginAttempt;
import com.springstarterkit.auth.repository.LoginAttemptRepository;
import com.springstarterkit.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoginAttemptServiceImpl implements LoginAttemptService {

    @Value("${app.security.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${app.security.lockout-duration-minutes:30}")
    private int lockoutDurationMinutes;

    private final LoginAttemptRepository loginAttemptRepository;
    private final UserRepository userRepository;

    @Override
    public boolean isBlocked(String email, String ipAddress) {
        long recentFailures = loginAttemptRepository.countRecentFailedAttempts(
                email,
                Instant.now().minus(lockoutDurationMinutes, ChronoUnit.MINUTES)
        );

        if (recentFailures >= maxFailedAttempts) {
            userRepository.findByEmail(email).ifPresent(user -> {
                if (user.isAccountNonLocked()) {
                    user.setAccountNonLocked(false);
                    userRepository.save(user);
                    log.warn("Account locked for user: {}", email);
                }
            });
            return true;
        }
        return false;
    }

    @Override
    public void recordFailedAttempt(String email, String ipAddress) {
        LoginAttempt attempt = LoginAttempt.builder()
                .email(email)
                .ipAddress(ipAddress)
                .success(false)
                .attemptedAt(Instant.now())
                .build();
        loginAttemptRepository.save(attempt);
    }

    @Override
    public void recordSuccessfulAttempt(String email, String ipAddress) {
        LoginAttempt attempt = LoginAttempt.builder()
                .email(email)
                .ipAddress(ipAddress)
                .success(true)
                .attemptedAt(Instant.now())
                .build();
        loginAttemptRepository.save(attempt);
    }

    @Override
    @Transactional
    public void resetFailedAttempts(String email) {
        loginAttemptRepository.deleteByEmail(email);
        userRepository.findByEmail(email).ifPresent(user -> {
            if (!user.isAccountNonLocked()) {
                user.setAccountNonLocked(true);
                userRepository.save(user);
            }
        });
    }
}
