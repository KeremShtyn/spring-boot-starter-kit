package com.springstarterkit.auth.service;

import java.time.Instant;
import java.util.UUID;

public interface TokenBlacklistService {

    void blacklistToken(String token, Instant expiresAt, UUID userId, String reason);

    boolean isBlacklisted(String token);
}
