package com.springstarterkit.security.util;

import com.springstarterkit.common.exception.UnauthorizedException;
import com.springstarterkit.security.model.UserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static UserPrincipal getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new UnauthorizedException("User not authenticated");
        }
        return (UserPrincipal) authentication.getPrincipal();
    }

    public static String getCurrentUserId() {
        return getCurrentUser().getId();
    }

    public static String getCurrentUsername() {
        return getCurrentUser().getUsername();
    }

    public static boolean hasRole(String role) {
        return getCurrentUser().getRoles().contains(role);
    }

    public static boolean hasPermission(String permission) {
        return getCurrentUser().getPermissions().contains(permission);
    }
}
