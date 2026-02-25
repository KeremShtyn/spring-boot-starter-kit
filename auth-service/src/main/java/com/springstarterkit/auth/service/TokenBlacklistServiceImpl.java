package com.springstarterkit.auth.service;

import com.springstarterkit.auth.entity.TokenBlacklist;
import com.springstarterkit.auth.repository.TokenBlacklistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TokenBlacklistServiceImpl implements TokenBlacklistService {

    private final TokenBlacklistRepository tokenBlacklistRepository;

    @Override
    public void blacklistToken(String token, Instant expiresAt, UUID userId, String reason) {
        String tokenHash = hashToken(token);
        if (tokenBlacklistRepository.existsByTokenHash(tokenHash)) {
            return;
        }
        TokenBlacklist entry = TokenBlacklist.builder()
                .tokenHash(tokenHash)
                .expiresAt(expiresAt)
                .userId(userId)
                .blacklistedAt(Instant.now())
                .reason(reason)
                .build();
        tokenBlacklistRepository.save(entry);
    }

    @Override
    public boolean isBlacklisted(String token) {
        String tokenHash = hashToken(token);
        return tokenBlacklistRepository.existsByTokenHash(tokenHash);
    }

    private String hashToken(String token) {
        return DigestUtils.md5DigestAsHex(token.getBytes(StandardCharsets.UTF_8));
    }
}
