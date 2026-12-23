package com.petcare.common.security;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Extracts Bearer JWT tokens, validates them, verifies active account status,
 * and populates the Spring Security context with {@link AuthPrincipal}.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final SecurityErrorHandlers securityErrorHandlers;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository,
            SecurityErrorHandlers securityErrorHandlers
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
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

        User user = userRepository.findById(parsedPrincipal.userId()).orElse(null);
        if (user == null) {
            SecurityContextHolder.clearContext();
            filterChain.doFilter(request, response);
            return;
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            SecurityContextHolder.clearContext();
            securityErrorHandlers.writeError(
                    response,
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_LOCKED,
                    "Tài khoản đã bị khóa"
            );
            return;
        }

        AuthPrincipal effectivePrincipal = new AuthPrincipal(user.getId(), user.getEmail(), user.getRole());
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
