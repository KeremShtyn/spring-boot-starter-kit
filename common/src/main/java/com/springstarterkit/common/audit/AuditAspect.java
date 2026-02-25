package com.springstarterkit.common.audit;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class AuditAspect {

    private final AuditLogService auditLogService;

    @Around("@annotation(auditable)")
    public Object audit(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {
        Object result = joinPoint.proceed();

        try {
            String userId = null;
            String username = null;

            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()
                    && !"anonymousUser".equals(authentication.getPrincipal())) {
                Object principal = authentication.getPrincipal();
                userId = extractPrincipalField(principal, "getId");
                username = extractPrincipalField(principal, "getUsername");
                if (username == null) {
                    username = (principal instanceof String s) ? s : authentication.getName();
                }
            }

            String ipAddress = null;
            String userAgent = null;
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                ipAddress = getClientIp(request);
                userAgent = request.getHeader("User-Agent");
            }

            // Fallback: extract user info from result (e.g., AuthResponse with nested user)
            if (userId == null && result != null) {
                userId = extractNestedField(result, "getUser", "getId");
                if (username == null) {
                    username = extractNestedField(result, "getUser", "getUsername");
                }
            }

            String entityId = extractEntityId(result);

            auditLogService.log(
                    auditable.action(),
                    auditable.entity(),
                    entityId,
                    userId,
                    username,
                    auditable.action() + " " + auditable.entity(),
                    ipAddress,
                    userAgent
            );
        } catch (Exception e) {
            log.warn("Failed to create audit log entry", e);
        }

        return result;
    }

    private String extractPrincipalField(Object principal, String methodName) {
        try {
            var method = principal.getClass().getMethod(methodName);
            Object value = method.invoke(principal);
            return value != null ? value.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private String extractNestedField(Object obj, String parentMethod, String childMethod) {
        try {
            var parent = obj.getClass().getMethod(parentMethod);
            Object nested = parent.invoke(obj);
            if (nested != null) {
                var child = nested.getClass().getMethod(childMethod);
                Object value = child.invoke(nested);
                return value != null ? value.toString() : null;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String extractEntityId(Object result) {
        if (result == null) {
            return null;
        }
        try {
            var method = result.getClass().getMethod("getId");
            Object id = method.invoke(result);
            return id != null ? id.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
