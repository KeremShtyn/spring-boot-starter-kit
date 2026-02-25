package com.springstarterkit.auth.security;

import com.springstarterkit.auth.service.TokenBlacklistService;
import com.springstarterkit.security.service.TokenValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlacklistTokenValidator implements TokenValidator {

    private final TokenBlacklistService tokenBlacklistService;

    @Override
    public boolean isTokenValid(String token) {
        return !tokenBlacklistService.isBlacklisted(token);
    }
}
