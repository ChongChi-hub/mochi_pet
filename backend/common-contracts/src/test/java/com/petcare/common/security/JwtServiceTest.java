package com.petcare.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petcare.common.domain.UserRole;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET =
            "test-only-secret-key-with-at-least-64-bytes-length-for-hs256-algorithm";

    private JwtProperties properties;
    private JwtService jwtService;
    private Instant fixedNow;

    @BeforeEach
    void setUp() {
        properties = new JwtProperties();
        properties.setSecret(SECRET);
        fixedNow = Instant.parse("2026-12-18T10:00:00Z");
        jwtService = new JwtService(properties, Clock.fixed(fixedNow, ZoneOffset.UTC));
    }

    @Test
    void generateAndParseRoundtripsUserIdEmailAndRole() {
        JwtSubject user = createUser(42L, "owner@petcare.local", UserRole.CUSTOMER);

        String token = jwtService.generateAccessToken(user);
        AuthPrincipal principal = jwtService.parseAndValidate(token);

        assertThat(token.split("\\.")).hasSize(3);
        assertThat(principal).isEqualTo(new AuthPrincipal(42L, "owner@petcare.local", UserRole.CUSTOMER));
    }

    @Test
    void generateAccessTokenUses15MinuteDefaultExpiration() {
        JwtSubject user = createUser(1L, "admin@petcare.local", UserRole.ADMIN);

        String token = jwtService.generateAccessToken(user);

        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        Claims claims = Jwts.parser()
                .clock(() -> Date.from(fixedNow))
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertThat(claims.getIssuedAt().toInstant()).isEqualTo(fixedNow);
        assertThat(claims.getExpiration().toInstant()).isEqualTo(fixedNow.plusSeconds(900));
    }

    @Test
    void parseAndValidateThrowsTokenInvalidOnExpiredToken() {
        JwtSubject user = createUser(7L, "sales@petcare.local", UserRole.SALES);
        String token = jwtService.generateAccessToken(user);

        JwtService laterJwtService = new JwtService(
                properties,
                Clock.fixed(fixedNow.plusSeconds(901), ZoneOffset.UTC)
        );

        assertThatThrownBy(() -> laterJwtService.parseAndValidate(token))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.TOKEN_INVALID));
    }

    @Test
    void parseAndValidateThrowsTokenInvalidOnTamperedToken() {
        JwtSubject user = createUser(9L, "groomer@petcare.local", UserRole.GROOMER);
        String token = jwtService.generateAccessToken(user);
        String[] parts = token.split("\\.");
        String tamperedSig = parts[2].substring(0, parts[2].length() - 2) + "aa";
        if (tamperedSig.equals(parts[2])) {
            tamperedSig = parts[2].substring(0, parts[2].length() - 2) + "bb";
        }
        String tampered = parts[0] + "." + parts[1] + "." + tamperedSig;

        assertThatThrownBy(() -> jwtService.parseAndValidate(tampered))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.TOKEN_INVALID));
    }

    @Test
    void parseAndValidateThrowsTokenInvalidOnDifferentSecretOrMalformedInput() {
        JwtProperties otherProps = new JwtProperties();
        otherProps.setSecret("another-secret-key-with-at-least-64-bytes-length-for-hs256-signing");
        JwtService otherService = new JwtService(otherProps, Clock.fixed(fixedNow, ZoneOffset.UTC));

        String foreignToken = otherService.generateAccessToken(
                createUser(11L, "other@petcare.local", UserRole.CUSTOMER)
        );

        assertThatThrownBy(() -> jwtService.parseAndValidate(foreignToken))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.TOKEN_INVALID));

        assertThatThrownBy(() -> jwtService.parseAndValidate("not.a.jwt"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.TOKEN_INVALID));

        assertThatThrownBy(() -> jwtService.parseAndValidate("   "))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.TOKEN_INVALID));

        assertThatThrownBy(() -> jwtService.parseAndValidate(null))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.TOKEN_INVALID));
    }

    private JwtSubject createUser(Long id, String email, UserRole role) {
        return new JwtSubject() {
            @Override
            public Long getId() {
                return id;
            }

            @Override
            public String getEmail() {
                return email;
            }

            @Override
            public UserRole getRole() {
                return role;
            }
        };
    }
}
