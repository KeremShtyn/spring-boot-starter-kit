package com.springstarterkit.auth.service;

public interface EmailService {

    void sendVerificationEmail(String to, String token);

    void sendPasswordResetEmail(String to, String token);

    void sendAccountLockedEmail(String to);
}
