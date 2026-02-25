package com.springstarterkit.security.service;

/**
 * Optional interface for additional token validation (e.g., blacklist checking).
 * If a bean implementing this interface is present, the JwtAuthenticationFilter
 * will call it after JWT signature validation to perform custom checks.
 */
@FunctionalInterface
public interface TokenValidator {

    /**
     * Check if the token is valid beyond signature verification.
     *
     * @param token the raw JWT token string
     * @return true if the token is valid, false if it should be rejected
     */
    boolean isTokenValid(String token);
}
