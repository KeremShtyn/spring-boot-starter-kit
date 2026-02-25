package com.springstarterkit.security.filter;

import com.springstarterkit.security.model.TokenClaims;
import com.springstarterkit.security.model.UserPrincipal;
import com.springstarterkit.security.service.JwtTokenProvider;
import com.springstarterkit.security.service.TokenValidator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final TokenValidator tokenValidator;

    @Autowired
    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider,
                                    @Autowired(required = false) TokenValidator tokenValidator) {
        this.tokenProvider = tokenProvider;
        this.tokenValidator = tokenValidator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String jwt = extractTokenFromHeader(request);
            if (StringUtils.hasText(jwt) && tokenProvider.validateToken(jwt)) {

                // Check token blacklist if a validator is configured
                if (tokenValidator != null && !tokenValidator.isTokenValid(jwt)) {
                    log.debug("Token rejected by TokenValidator");
                    filterChain.doFilter(request, response);
                    return;
                }

                TokenClaims claims = tokenProvider.extractClaims(jwt);

                if (!"ACCESS".equals(claims.getTokenType())) {
                    filterChain.doFilter(request, response);
                    return;
                }

                UserPrincipal principal = UserPrincipal.builder()
                        .id(claims.getUserId())
                        .username(claims.getUsername())
                        .roles(claims.getRoles())
                        .permissions(claims.getPermissions())
                        .build();

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                principal,
                                null,
                                principal.getAuthorities()
                        );
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception ex) {
            log.error("Could not set user authentication in security context", ex);
        }

        filterChain.doFilter(request, response);
    }

    private String extractTokenFromHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
