package com.springstarterkit.auth.service;

import com.springstarterkit.auth.entity.RefreshToken;
import com.springstarterkit.auth.entity.User;

public interface RefreshTokenService {

    RefreshToken createRefreshToken(User user, String ipAddress, String deviceInfo);

    RefreshToken validateRefreshToken(String token);

    void revokeToken(String token);

    void revokeAllUserTokens(User user);
}
