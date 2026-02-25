package com.springstarterkit.common.audit;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Optional;

@Component("springSecurityAuditorAware")
public class SpringSecurityAuditorAware implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .filter(Authentication::isAuthenticated)
                .filter(auth -> !"anonymousUser".equals(auth.getPrincipal()))
                .map(this::extractUsername);
    }

    private String extractUsername(Authentication authentication) {
        Object principal = authentication.getPrincipal();

        if (principal instanceof UserDetails userDetails) {
            return userDetails.getUsername();
        }

        if (principal instanceof String str) {
            return str;
        }

        // Support UserPrincipal or any principal with a getUsername() method
        // without requiring a direct dependency on security-lib
        try {
            Method method = principal.getClass().getMethod("getUsername");
            Object result = method.invoke(principal);
            if (result instanceof String username) {
                return username;
            }
        } catch (Exception ignored) {
            // Fall through
        }

        return authentication.getName();
    }
}
