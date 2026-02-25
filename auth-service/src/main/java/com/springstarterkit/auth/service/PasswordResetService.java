package com.springstarterkit.auth.service;

import com.springstarterkit.auth.dto.request.PasswordResetConfirmRequest;

public interface PasswordResetService {

    void requestPasswordReset(String email);

    void confirmPasswordReset(PasswordResetConfirmRequest request);
}
