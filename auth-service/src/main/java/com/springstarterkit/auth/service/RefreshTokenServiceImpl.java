package com.springstarterkit.auth.service;

import com.springstarterkit.auth.entity.RefreshToken;
import com.springstarterkit.auth.entity.User;
import com.springstarterkit.auth.repository.RefreshTokenRepository;
import com.springstarterkit.common.exception.UnauthorizedException;
import com.springstarterkit.security.config.JwtProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProperties jwtProperties;

    @Override
    public RefreshToken createRefreshToken(User user, String ipAddress, String deviceInfo) {
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())
                .expiresAt(Instant.now().plusMillis(jwtProperties.getRefreshTokenExpirationMs()))
                .ipAddress(ipAddress)
                .deviceInfo(deviceInfo)
                .createdAt(Instant.now())
                .build();
        return refreshTokenRepository.save(refreshToken);
    }

    @Override
    public RefreshToken validateRefreshToken(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (refreshToken.isExpired()) {
            refreshTokenRepository.delete(refreshToken);
            throw new UnauthorizedException("Refresh token has expired. Please login again.");
        }

        if (refreshToken.isRevoked()) {
            // Potential token theft - revoke ALL tokens for this user
            refreshTokenRepository.revokeAllByUser(refreshToken.getUser());
            log.warn("Revoked refresh token reuse detected for user: {}. All tokens revoked.",
                    refreshToken.getUser().getEmail());
            throw new UnauthorizedException("Refresh token has been revoked. All sessions terminated for security.");
        }

        return refreshToken;
    }

    @Override
    @Transactional
    public void revokeToken(String token) {
        refreshTokenRepository.findByToken(token).ifPresent(rt -> {
            rt.setRevoked(true);
            refreshTokenRepository.save(rt);
        });
    }

    @Override
    @Transactional
    public void revokeAllUserTokens(User user) {
        refreshTokenRepository.revokeAllByUser(user);
    }
}
