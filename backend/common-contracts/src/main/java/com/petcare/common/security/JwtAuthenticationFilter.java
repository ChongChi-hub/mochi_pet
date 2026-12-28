package com.petcare.common.security;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Extracts Bearer JWT tokens, validates them, optionally checks active account status via {@link ActiveAccountVerifier},
 * and populates the Spring Security context with {@link AuthPrincipal}.
 */
@Component
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final ObjectProvider<ActiveAccountVerifier> activeAccountVerifierProvider;
    private final SecurityErrorHandlers securityErrorHandlers;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            ObjectProvider<ActiveAccountVerifier> activeAccountVerifierProvider,
            SecurityErrorHandlers securityErrorHandlers
    ) {
        this.jwtService = jwtService;
        this.activeAccountVerifierProvider = activeAccountVerifierProvider;
        this.securityErrorHandlers = securityErrorHandlers;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        AuthPrincipal parsedPrincipal;
        try {
            parsedPrincipal = jwtService.parseAndValidate(token);
        } catch (AppException ex) {
            SecurityContextHolder.clearContext();
            filterChain.doFilter(request, response);
            return;
        }

        ActiveAccountVerifier verifier = activeAccountVerifierProvider.getIfAvailable();
        ActiveAccountVerifier.AccountVerificationResult verification = verifier != null
                ? verifier.verify(parsedPrincipal.userId())
                : new ActiveAccountVerifier.AccountVerificationResult(ActiveAccountVerifier.Status.ACTIVE, parsedPrincipal);
        if (verification.status() == ActiveAccountVerifier.Status.NOT_FOUND) {
            SecurityContextHolder.clearContext();
            filterChain.doFilter(request, response);
            return;
        }

        if (verification.status() == ActiveAccountVerifier.Status.LOCKED) {
            SecurityContextHolder.clearContext();
            securityErrorHandlers.writeError(
                    response,
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_LOCKED,
                    "Tài khoản đã bị khóa"
            );
            return;
        }

        AuthPrincipal effectivePrincipal = verification.principal();
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                effectivePrincipal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + effectivePrincipal.role().name()))
        );
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }
}
