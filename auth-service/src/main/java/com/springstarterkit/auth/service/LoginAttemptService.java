package com.springstarterkit.auth.service;

public interface LoginAttemptService {

    boolean isBlocked(String email, String ipAddress);

    void recordFailedAttempt(String email, String ipAddress);

    void recordSuccessfulAttempt(String email, String ipAddress);

    void resetFailedAttempts(String email);
}
