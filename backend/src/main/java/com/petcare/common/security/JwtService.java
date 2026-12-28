package com.petcare.common.security;

import com.petcare.common.domain.UserRole;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * Generates and validates HS256 JWT access tokens.
 */
@Service
@EnableConfigurationProperties(JwtProperties.class)
public class JwtService {

    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_ROLE = "role";
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey signingKey;
    private final long accessExpirationMs;
    private final Clock clock;

    @Autowired
    public JwtService(JwtProperties properties) {
        this(properties, Clock.systemUTC());
    }

    JwtService(JwtProperties properties, Clock clock) {
        if (properties == null || properties.getSecret() == null || properties.getSecret().isBlank()) {
            throw new IllegalArgumentException("app.jwt.secret must not be blank");
        }
        byte[] secretBytes = properties.getSecret().getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("app.jwt.secret must be at least 32 bytes for HS256");
        }
        if (properties.getAccessExpirationMs() <= 0) {
            throw new IllegalArgumentException("app.jwt.access-expiration-ms must be positive");
        }
        this.signingKey = Keys.hmacShaKeyFor(secretBytes);
        this.accessExpirationMs = properties.getAccessExpirationMs();
        this.clock = clock;
    }

    /**
     * Issues a signed HS256 access token containing the subject's id, email, and role.
     */
    public String generateAccessToken(JwtSubject subject) {
        if (subject == null) {
            throw new IllegalArgumentException("User id, email, and role are required to issue an access token");
        }
        return generateAccessToken(subject.getId(), subject.getEmail(), subject.getRole());
    }

    /**
     * Issues a signed HS256 access token from explicit primitive identity claims.
     */
    public String generateAccessToken(Long userId, String email, UserRole role) {
        if (userId == null || email == null || role == null) {
            throw new IllegalArgumentException("User id, email, and role are required to issue an access token");
        }

        Instant now = clock.instant();
        Instant expiresAt = now.plusMillis(accessExpirationMs);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(CLAIM_EMAIL, email)
                .claim(CLAIM_ROLE, role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Verifies token signature and expiration and extracts the authenticated principal.
     */
    public AuthPrincipal parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            throw new AppException(ErrorCode.TOKEN_INVALID, "Access token không hợp lệ hoặc đã hết hạn");
        }

        try {
            Claims claims = Jwts.parser()
                    .clock(() -> Date.from(clock.instant()))
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String subject = claims.getSubject();
            String email = claims.get(CLAIM_EMAIL, String.class);
            String roleClaim = claims.get(CLAIM_ROLE, String.class);
            if (subject == null || subject.isBlank()
                    || email == null || email.isBlank()
                    || roleClaim == null || roleClaim.isBlank()) {
                throw new AppException(ErrorCode.TOKEN_INVALID, "Access token không hợp lệ hoặc đã hết hạn");
            }

            Long userId = Long.parseLong(subject);
            UserRole role = UserRole.valueOf(roleClaim);
            return new AuthPrincipal(userId, email, role);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new AppException(ErrorCode.TOKEN_INVALID, "Access token không hợp lệ hoặc đã hết hạn");
        }
    }
}
