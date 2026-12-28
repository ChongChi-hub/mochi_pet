package com.petcare.auth.service;

import com.petcare.auth.domain.PasswordResetToken;
import com.petcare.auth.domain.RefreshToken;
import com.petcare.auth.domain.RegistrationOtp;
import com.petcare.auth.dto.AuthResponse;
import com.petcare.auth.dto.ChangePasswordRequest;
import com.petcare.auth.dto.ForgotPasswordRequest;
import com.petcare.auth.dto.LoginRequest;
import com.petcare.auth.dto.LogoutRequest;
import com.petcare.auth.dto.RefreshRequest;
import com.petcare.auth.dto.RegisterOtpResponse;
import com.petcare.auth.dto.RegisterRequest;
import com.petcare.auth.dto.ResendRegistrationOtpRequest;
import com.petcare.auth.dto.ResetPasswordRequest;
import com.petcare.auth.dto.VerifyRegistrationOtpRequest;
import com.petcare.auth.repository.PasswordResetTokenRepository;
import com.petcare.auth.repository.RefreshTokenRepository;
import com.petcare.auth.repository.RegistrationOtpRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.security.JwtProperties;
import com.petcare.common.security.JwtService;
import com.petcare.common.security.TokenHashService;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Core authentication service handling registration, login, refresh token rotation,
 * logout, password changes, and hashed single-use password reset tokens.
 */
@Service
public class AuthService {

    private static final long RESET_TOKEN_TTL_MINUTES = 30L;
    private static final long OTP_TTL_MINUTES = 10L;
    private static final long OTP_RESEND_COOLDOWN_SECONDS = 60L;
    private static final int MAX_OTP_ATTEMPTS = 5;
    private static final int MAX_OTP_RESENDS = 5;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final RegistrationOtpRepository registrationOtpRepository;
    private final TokenHashService tokenHashService;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;
    private final LoginRateLimiter loginRateLimiter;
    private final AuthEmailService authEmailService;
    private final TransactionTemplate writeTx;
    private final Clock clock;

    @Autowired
    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            RegistrationOtpRepository registrationOtpRepository,
            TokenHashService tokenHashService,
            JwtService jwtService,
            JwtProperties jwtProperties,
            PasswordEncoder passwordEncoder,
            LoginRateLimiter loginRateLimiter,
            AuthEmailService authEmailService,
            PlatformTransactionManager transactionManager
    ) {
        this(
                userRepository,
                refreshTokenRepository,
                passwordResetTokenRepository,
                registrationOtpRepository,
                tokenHashService,
                jwtService,
                jwtProperties,
                passwordEncoder,
                loginRateLimiter,
                authEmailService,
                transactionManager,
                Clock.systemUTC()
        );
    }

    AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            RegistrationOtpRepository registrationOtpRepository,
            TokenHashService tokenHashService,
            JwtService jwtService,
            JwtProperties jwtProperties,
            PasswordEncoder passwordEncoder,
            LoginRateLimiter loginRateLimiter,
            AuthEmailService authEmailService,
            PlatformTransactionManager transactionManager,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.registrationOtpRepository = registrationOtpRepository;
        this.tokenHashService = tokenHashService;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.passwordEncoder = passwordEncoder;
        this.loginRateLimiter = loginRateLimiter;
        this.authEmailService = authEmailService;
        this.writeTx = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    @Transactional
    public RegisterOtpResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new AppException(ErrorCode.EMAIL_EXISTS, "Email đã được đăng ký");
        }

        Instant now = clock.instant();
        RegistrationOtp existing = registrationOtpRepository
                .findLatestActiveByEmailForUpdate(normalizedEmail)
                .orElse(null);
        if (existing != null
                && !existing.getExpiresAt().isBefore(now)
                && existing.getLastSentAt().plusSeconds(OTP_RESEND_COOLDOWN_SECONDS).isAfter(now)) {
            throw new AppException(ErrorCode.RATE_LIMITED, "Vui lòng đợi trước khi yêu cầu mã OTP mới");
        }

        registrationOtpRepository.consumeAllActiveByEmail(normalizedEmail, now);

        String rawOtp = generateSixDigitOtp();
        String fullName = request.fullName().trim();

        RegistrationOtp pending = new RegistrationOtp();
        pending.setEmail(normalizedEmail);
        pending.setPasswordHash(passwordEncoder.encode(request.password()));
        pending.setFullName(fullName);
        pending.setPhone(normalizeOptionalPhone(request.phone()));
        pending.setOtpHash(tokenHashService.sha256Hex(otpHashInput(normalizedEmail, rawOtp)));
        pending.setAttemptCount(0);
        pending.setResendCount(0);
        pending.setLastSentAt(now);
        pending.setExpiresAt(now.plus(OTP_TTL_MINUTES, ChronoUnit.MINUTES));
        registrationOtpRepository.save(pending);

        scheduleAfterCommit(() ->
                authEmailService.sendRegistrationOtpEmail(normalizedEmail, fullName, rawOtp, OTP_TTL_MINUTES)
        );
        return buildOtpResponse(normalizedEmail);
    }

    public AuthResponse verifyRegistrationOtp(VerifyRegistrationOtpRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        String rawOtp = request.otp().trim();

        VerifyOutcome outcome = writeTx.execute(status -> {
            Instant now = clock.instant();
            RegistrationOtp pending = registrationOtpRepository
                    .findLatestActiveByEmailForUpdate(normalizedEmail)
                    .orElse(null);

            if (pending == null || pending.getExpiresAt().isBefore(now)) {
                return new VerifyOutcome.Failure(
                        ErrorCode.TOKEN_INVALID,
                        HttpStatus.BAD_REQUEST,
                        "Mã OTP không hợp lệ hoặc đã hết hạn"
                );
            }

            if (pending.getAttemptCount() >= MAX_OTP_ATTEMPTS) {
                pending.setConsumedAt(now);
                registrationOtpRepository.saveAndFlush(pending);
                return new VerifyOutcome.Failure(
                        ErrorCode.RATE_LIMITED,
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Bạn đã nhập sai mã OTP quá nhiều lần. Vui lòng yêu cầu mã mới"
                );
            }

            if (!tokenHashService.matchesHash(otpHashInput(normalizedEmail, rawOtp), pending.getOtpHash())) {
                int nextAttempts = pending.getAttemptCount() + 1;
                pending.setAttemptCount(nextAttempts);
                if (nextAttempts >= MAX_OTP_ATTEMPTS) {
                    pending.setConsumedAt(now);
                    registrationOtpRepository.saveAndFlush(pending);
                    return new VerifyOutcome.Failure(
                            ErrorCode.RATE_LIMITED,
                            HttpStatus.TOO_MANY_REQUESTS,
                            "Bạn đã nhập sai mã OTP quá nhiều lần. Vui lòng yêu cầu mã mới"
                    );
                }
                registrationOtpRepository.saveAndFlush(pending);
                return new VerifyOutcome.Failure(
                        ErrorCode.VALIDATION_ERROR,
                        HttpStatus.BAD_REQUEST,
                        "Mã OTP không chính xác"
                );
            }

            if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                pending.setConsumedAt(now);
                registrationOtpRepository.saveAndFlush(pending);
                return new VerifyOutcome.Failure(
                        ErrorCode.EMAIL_EXISTS,
                        HttpStatus.CONFLICT,
                        "Email đã được đăng ký"
                );
            }

            pending.setConsumedAt(now);
            registrationOtpRepository.save(pending);

            User user = new User();
            user.setEmail(normalizedEmail);
            user.setPasswordHash(pending.getPasswordHash());
            user.setFullName(pending.getFullName());
            user.setPhone(pending.getPhone());
            user.setRole(UserRole.CUSTOMER);
            user.setStatus(UserStatus.ACTIVE);

            try {
                user = userRepository.saveAndFlush(user);
            } catch (DataIntegrityViolationException ex) {
                throw new AppException(ErrorCode.EMAIL_EXISTS, "Email đã được đăng ký");
            }

            return new VerifyOutcome.Success(issueAuthResponse(user));
        });

        if (outcome instanceof VerifyOutcome.Failure failure) {
            throw new AppException(failure.errorCode(), failure.httpStatus(), failure.message());
        }
        return ((VerifyOutcome.Success) outcome).authResponse();
    }

    @Transactional
    public RegisterOtpResponse resendRegistrationOtp(ResendRegistrationOtpRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new AppException(ErrorCode.EMAIL_EXISTS, "Email đã được đăng ký");
        }

        Instant now = clock.instant();
        RegistrationOtp pending = registrationOtpRepository
                .findLatestActiveByEmailForUpdate(normalizedEmail)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy yêu cầu đăng ký đang chờ xác thực"));

        if (pending.getLastSentAt().plusSeconds(OTP_RESEND_COOLDOWN_SECONDS).isAfter(now)) {
            throw new AppException(ErrorCode.RATE_LIMITED, "Vui lòng đợi trước khi yêu cầu mã OTP mới");
        }

        if (pending.getResendCount() >= MAX_OTP_RESENDS) {
            throw new AppException(
                    ErrorCode.RATE_LIMITED,
                    "Đã vượt quá số lần gửi lại mã OTP. Vui lòng đăng ký lại"
            );
        }

        String rawOtp = generateSixDigitOtp();
        pending.setOtpHash(tokenHashService.sha256Hex(otpHashInput(normalizedEmail, rawOtp)));
        pending.setAttemptCount(0);
        pending.setResendCount(pending.getResendCount() + 1);
        pending.setLastSentAt(now);
        pending.setExpiresAt(now.plus(OTP_TTL_MINUTES, ChronoUnit.MINUTES));
        registrationOtpRepository.save(pending);

        String recipientName = pending.getFullName();
        scheduleAfterCommit(() ->
                authEmailService.sendRegistrationOtpEmail(normalizedEmail, recipientName, rawOtp, OTP_TTL_MINUTES)
        );
        return buildOtpResponse(normalizedEmail);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String clientIp) {
        String normalizedEmail = normalizeEmail(request.email());
        loginRateLimiter.checkAndRecordAttempt(clientIp, normalizedEmail);

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Email hoặc mật khẩu không chính xác"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Email hoặc mật khẩu không chính xác");
        }

        requireActiveUser(user);
        return issueAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        String tokenHash = tokenHashService.sha256Hex(request.refreshToken());
        RefreshToken existingToken = refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new AppException(ErrorCode.TOKEN_INVALID, "Refresh token không hợp lệ hoặc đã hết hạn"));

        if (!tokenHashService.matchesHash(request.refreshToken(), existingToken.getTokenHash())
                || existingToken.isRevoked()
                || existingToken.getExpiresAt().isBefore(Instant.now())) {
            throw new AppException(ErrorCode.TOKEN_INVALID, "Refresh token không hợp lệ hoặc đã hết hạn");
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
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập"));

        requireActiveUser(user);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Mật khẩu hiện tại không chính xác");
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
                        "Mã đặt lại mật khẩu không hợp lệ hoặc đã hết hạn"
                ));

        if (!tokenHashService.matchesHash(request.token(), resetToken.getTokenHash())
                || resetToken.getUsedAt() != null
                || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new AppException(
                    ErrorCode.TOKEN_INVALID,
                    HttpStatus.BAD_REQUEST,
                    "Mã đặt lại mật khẩu không hợp lệ hoặc đã hết hạn"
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
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập");
        }
    }

    private void requireActiveUser(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AppException(ErrorCode.ACCOUNT_LOCKED, "Tài khoản đã bị khóa");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String generateSixDigitOtp() {
        return "%06d".formatted(SECURE_RANDOM.nextInt(1_000_000));
    }

    private String otpHashInput(String normalizedEmail, String rawOtp) {
        return normalizedEmail + ":" + rawOtp;
    }

    private RegisterOtpResponse buildOtpResponse(String normalizedEmail) {
        return new RegisterOtpResponse(
                normalizedEmail,
                OTP_TTL_MINUTES * 60L,
                OTP_RESEND_COOLDOWN_SECONDS
        );
    }

    private sealed interface VerifyOutcome permits VerifyOutcome.Success, VerifyOutcome.Failure {
        record Success(AuthResponse authResponse) implements VerifyOutcome {
        }

        record Failure(ErrorCode errorCode, HttpStatus httpStatus, String message) implements VerifyOutcome {
        }
    }

    private String normalizeOptionalPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return phone.trim();
    }
}
