package com.petcare.auth.service;

import com.petcare.auth.domain.PasswordResetToken;
import com.petcare.auth.domain.RefreshToken;
import com.petcare.auth.dto.AuthResponse;
import com.petcare.auth.dto.ChangePasswordRequest;
import com.petcare.auth.dto.ForgotPasswordRequest;
import com.petcare.auth.dto.LoginRequest;
import com.petcare.auth.dto.LogoutRequest;
import com.petcare.auth.dto.RefreshRequest;
import com.petcare.auth.dto.RegisterRequest;
import com.petcare.auth.dto.ResetPasswordRequest;
import com.petcare.auth.repository.PasswordResetTokenRepository;
import com.petcare.auth.repository.RefreshTokenRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.security.JwtProperties;
import com.petcare.common.security.JwtService;
import com.petcare.common.security.TokenHashService;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Core authentication service handling registration, login, refresh token rotation,
 * logout, password changes, and hashed single-use password reset tokens.
 */
@Service
public class AuthService {

    private static final long RESET_TOKEN_TTL_MINUTES = 30L;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final TokenHashService tokenHashService;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;
    private final LoginRateLimiter loginRateLimiter;
    private final AuthEmailService authEmailService;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            TokenHashService tokenHashService,
            JwtService jwtService,
            JwtProperties jwtProperties,
            PasswordEncoder passwordEncoder,
            LoginRateLimiter loginRateLimiter,
            AuthEmailService authEmailService
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.tokenHashService = tokenHashService;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.passwordEncoder = passwordEncoder;
        this.loginRateLimiter = loginRateLimiter;
        this.authEmailService = authEmailService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new AppException(ErrorCode.EMAIL_EXISTS, "Email is already registered");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(normalizeOptionalPhone(request.phone()));
        user.setRole(UserRole.CUSTOMER);
        user.setStatus(UserStatus.ACTIVE);

        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ErrorCode.EMAIL_EXISTS, "Email is already registered");
        }

        return issueAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String clientIp) {
        String normalizedEmail = normalizeEmail(request.email());
        loginRateLimiter.checkAndRecordAttempt(clientIp, normalizedEmail);

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Invalid email or password");
        }

        requireActiveUser(user);
        return issueAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        String tokenHash = tokenHashService.sha256Hex(request.refreshToken());
        RefreshToken existingToken = refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new AppException(ErrorCode.TOKEN_INVALID, "Invalid or expired refresh token"));

        if (!tokenHashService.matchesHash(request.refreshToken(), existingToken.getTokenHash())
                || existingToken.isRevoked()
                || existingToken.getExpiresAt().isBefore(Instant.now())) {
            throw new AppException(ErrorCode.TOKEN_INVALID, "Invalid or expired refresh token");
        }

        User user = existingToken.getUser();
        requireActiveUser(user);

        existingToken.setRevoked(true);
        refreshTokenRepository.save(existingToken);

        return issueAuthResponse(user);
    }

    @Transactional
    public void logout(AuthPrincipal principal, LogoutRequest request) {
        requirePrincipal(principal);
        String tokenHash = tokenHashService.sha256Hex(request.refreshToken());
        refreshTokenRepository.findByTokenHashForUpdate(tokenHash).ifPresent(token -> {
            if (tokenHashService.matchesHash(request.refreshToken(), token.getTokenHash())
                    && token.getUser().getId().equals(principal.userId())
                    && !token.isRevoked()) {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional
    public void changePassword(AuthPrincipal principal, ChangePasswordRequest request) {
        requirePrincipal(principal);
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Authentication required"));

        requireActiveUser(user);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null || user.getStatus() != UserStatus.ACTIVE) {
            return;
        }

        passwordResetTokenRepository.invalidateActiveByUserId(user.getId());

        String rawResetToken = tokenHashService.generateOpaqueToken();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(tokenHashService.sha256Hex(rawResetToken));
        resetToken.setExpiresAt(Instant.now().plus(RESET_TOKEN_TTL_MINUTES, ChronoUnit.MINUTES));
        passwordResetTokenRepository.save(resetToken);

        String recipientEmail = user.getEmail();
        scheduleAfterCommit(() -> authEmailService.sendPasswordResetEmail(recipientEmail, rawResetToken));
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String tokenHash = tokenHashService.sha256Hex(request.token());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new AppException(
                        ErrorCode.TOKEN_INVALID,
                        HttpStatus.BAD_REQUEST,
                        "Invalid or expired password reset token"
                ));

        if (!tokenHashService.matchesHash(request.token(), resetToken.getTokenHash())
                || resetToken.getUsedAt() != null
                || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new AppException(
                    ErrorCode.TOKEN_INVALID,
                    HttpStatus.BAD_REQUEST,
                    "Invalid or expired password reset token"
            );
        }

        User user = resetToken.getUser();
        requireActiveUser(user);

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        resetToken.setUsedAt(Instant.now());
        passwordResetTokenRepository.save(resetToken);

        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    private AuthResponse issueAuthResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = tokenHashService.generateOpaqueToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(tokenHashService.sha256Hex(rawRefreshToken));
        refreshToken.setExpiresAt(Instant.now().plus(jwtProperties.getRefreshExpirationDays(), ChronoUnit.DAYS));
        refreshToken.setRevoked(false);
        refreshTokenRepository.save(refreshToken);

        long expiresInSeconds = Math.max(1L, jwtProperties.getAccessExpirationMs() / 1000L);
        return AuthResponse.from(user, accessToken, rawRefreshToken, expiresInSeconds);
    }

    private void scheduleAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private void requirePrincipal(AuthPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }
    }

    private void requireActiveUser(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AppException(ErrorCode.ACCOUNT_LOCKED, "Account is locked");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeOptionalPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return phone.trim();
    }
}
