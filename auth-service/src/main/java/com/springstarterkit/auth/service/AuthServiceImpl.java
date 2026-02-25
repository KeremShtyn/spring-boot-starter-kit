package com.springstarterkit.auth.service;

import com.springstarterkit.auth.dto.request.LoginRequest;
import com.springstarterkit.auth.dto.request.PasswordResetConfirmRequest;
import com.springstarterkit.auth.dto.request.RefreshTokenRequest;
import com.springstarterkit.auth.dto.request.RegisterRequest;
import com.springstarterkit.auth.dto.response.AuthResponse;
import com.springstarterkit.auth.entity.RefreshToken;
import com.springstarterkit.auth.entity.Role;
import com.springstarterkit.auth.entity.User;
import com.springstarterkit.auth.enums.RoleName;
import com.springstarterkit.auth.mapper.UserMapper;
import com.springstarterkit.auth.repository.RoleRepository;
import com.springstarterkit.auth.repository.UserRepository;
import com.springstarterkit.common.audit.AuditAction;
import com.springstarterkit.common.audit.Auditable;
import com.springstarterkit.common.exception.BadRequestException;
import com.springstarterkit.common.exception.ConflictException;
import com.springstarterkit.common.exception.UnauthorizedException;
import com.springstarterkit.security.model.UserPrincipal;
import com.springstarterkit.security.service.JwtTokenProvider;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final TokenBlacklistService tokenBlacklistService;
    private final LoginAttemptService loginAttemptService;
    private final EmailVerificationService emailVerificationService;
    private final PasswordResetService passwordResetService;
    private final UserMapper userMapper;
    private final AuthenticationManager authenticationManager;

    @Value("${app.features.email-verification:false}")
    private boolean emailVerificationEnabled;

    @Override
    @Auditable(action = AuditAction.CREATE, entity = "User")
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email is already registered");
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("Username is already taken");
        }

        Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                .orElseThrow(() -> new BadRequestException("Default role not found. Please run DataInitializer."));

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .roles(Set.of(userRole))
                .enabled(!emailVerificationEnabled)
                .emailVerified(!emailVerificationEnabled)
                .build();

        user = userRepository.save(user);

        if (emailVerificationEnabled) {
            emailVerificationService.sendVerificationToken(user);
        }

        return buildAuthResponse(user, null, null);
    }

    @Override
    @Auditable(action = AuditAction.LOGIN, entity = "User")
    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String ipAddress = getClientIp(httpRequest);

        if (loginAttemptService.isBlocked(request.getUsernameOrEmail(), ipAddress)) {
            throw new UnauthorizedException("Account is locked due to too many failed login attempts. Please try again later.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsernameOrEmail(), request.getPassword())
            );
        } catch (BadCredentialsException e) {
            loginAttemptService.recordFailedAttempt(request.getUsernameOrEmail(), ipAddress);
            throw new UnauthorizedException("Invalid email or password");
        } catch (DisabledException e) {
            throw new UnauthorizedException("Account is not verified. Please check your email.");
        } catch (LockedException e) {
            throw new UnauthorizedException("Account is locked. Please contact support.");
        }

        loginAttemptService.recordSuccessfulAttempt(request.getUsernameOrEmail(), ipAddress);

        User user = userRepository.findByUsernameOrEmail(request.getUsernameOrEmail(), request.getUsernameOrEmail())
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        String deviceInfo = httpRequest.getHeader("User-Agent");
        return buildAuthResponse(user, ipAddress, deviceInfo);
    }

    @Override
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        RefreshToken refreshToken = refreshTokenService.validateRefreshToken(request.getRefreshToken());

        // Revoke old refresh token (rotation)
        refreshTokenService.revokeToken(request.getRefreshToken());

        User user = refreshToken.getUser();
        return buildAuthResponse(user, refreshToken.getIpAddress(), refreshToken.getDeviceInfo());
    }

    @Override
    @Auditable(action = AuditAction.LOGOUT, entity = "User")
    public void logout(String accessToken, String refreshToken) {
        try {
            var claims = tokenProvider.extractClaims(accessToken);
            tokenBlacklistService.blacklistToken(
                    accessToken,
                    claims.getExpiration().toInstant(),
                    UUID.fromString(claims.getUserId()),
                    "User logout"
            );
        } catch (Exception e) {
            log.warn("Failed to blacklist access token during logout", e);
        }

        if (refreshToken != null) {
            refreshTokenService.revokeToken(refreshToken);
        }
    }

    @Override
    public void verifyEmail(String token) {
        emailVerificationService.verifyEmail(token);
    }

    @Override
    public void resendVerificationEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));
        if (user.isEmailVerified()) {
            throw new BadRequestException("Email is already verified");
        }
        emailVerificationService.sendVerificationToken(user);
    }

    @Override
    public void requestPasswordReset(String email) {
        passwordResetService.requestPasswordReset(email);
    }

    @Override
    public void confirmPasswordReset(PasswordResetConfirmRequest request) {
        passwordResetService.confirmPasswordReset(request);
    }

    private AuthResponse buildAuthResponse(User user, String ipAddress, String deviceInfo) {
        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toList());

        List<String> permissions = user.getRoles().stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(permission -> permission.getName().name())
                .distinct()
                .collect(Collectors.toList());

        UserPrincipal principal = UserPrincipal.builder()
                .id(user.getId().toString())
                .username(user.getUsername())
                .email(user.getEmail())
                .roles(roles)
                .permissions(permissions)
                .build();

        String accessToken = tokenProvider.generateAccessToken(principal);

        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user, ipAddress, deviceInfo);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .expiresIn(tokenProvider.getAccessTokenExpirationMs() / 1000)
                .user(userMapper.toUserResponse(user))
                .build();
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
