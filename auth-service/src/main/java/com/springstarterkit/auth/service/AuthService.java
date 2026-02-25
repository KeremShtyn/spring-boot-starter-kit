package com.springstarterkit.auth.service;

import com.springstarterkit.auth.dto.request.LoginRequest;
import com.springstarterkit.auth.dto.request.PasswordResetConfirmRequest;
import com.springstarterkit.auth.dto.request.RefreshTokenRequest;
import com.springstarterkit.auth.dto.request.RegisterRequest;
import com.springstarterkit.auth.dto.response.AuthResponse;
import jakarta.servlet.http.HttpServletRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request, HttpServletRequest httpRequest);

    AuthResponse refreshToken(RefreshTokenRequest request);

    void logout(String accessToken, String refreshToken);

    void verifyEmail(String token);

    void resendVerificationEmail(String email);

    void requestPasswordReset(String email);

    void confirmPasswordReset(PasswordResetConfirmRequest request);
}
