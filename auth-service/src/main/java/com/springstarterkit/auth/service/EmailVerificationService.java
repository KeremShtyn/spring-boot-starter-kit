package com.springstarterkit.auth.service;

import com.springstarterkit.auth.entity.User;

public interface EmailVerificationService {

    void sendVerificationToken(User user);

    void verifyEmail(String token);
}
