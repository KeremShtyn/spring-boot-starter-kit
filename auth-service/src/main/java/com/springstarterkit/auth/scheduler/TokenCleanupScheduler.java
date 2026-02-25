package com.springstarterkit.auth.scheduler;

import com.springstarterkit.auth.repository.EmailVerificationTokenRepository;
import com.springstarterkit.auth.repository.PasswordResetTokenRepository;
import com.springstarterkit.auth.repository.RefreshTokenRepository;
import com.springstarterkit.auth.repository.TokenBlacklistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class TokenCleanupScheduler {

    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Scheduled(cron = "0 0 */6 * * *") // Every 6 hours
    @Transactional
    public void cleanupExpiredTokens() {
        Instant now = Instant.now();
        int refreshDeleted = refreshTokenRepository.deleteAllExpiredBefore(now);
        int blacklistDeleted = tokenBlacklistRepository.deleteAllExpiredBefore(now);
        int resetDeleted = passwordResetTokenRepository.deleteAllExpiredOrUsed(now);
        int verificationDeleted = emailVerificationTokenRepository.deleteAllExpiredOrUsed(now);

        log.info("Token cleanup completed: refresh={}, blacklist={}, reset={}, verification={}",
                refreshDeleted, blacklistDeleted, resetDeleted, verificationDeleted);
    }
}
