package com.petcare.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.auth.domain.PasswordResetToken;
import com.petcare.auth.domain.RefreshToken;
import com.petcare.auth.domain.RegistrationOtp;
import com.petcare.auth.dto.ForgotPasswordRequest;
import com.petcare.auth.dto.RegisterRequest;
import com.petcare.auth.repository.PasswordResetTokenRepository;
import com.petcare.auth.repository.RefreshTokenRepository;
import com.petcare.auth.repository.RegistrationOtpRepository;
import com.petcare.auth.service.AuthEmailService;
import com.petcare.auth.service.AuthService;
import com.petcare.auth.service.LoginRateLimiter;
import com.petcare.common.security.TokenHashService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

@AutoConfigureMockMvc
class AuthIntegrationTest extends AbstractIntegrationTest {

    private static final Pattern RESET_TOKEN_PATTERN = Pattern.compile("token=([A-Za-z0-9_-]+)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private RegistrationOtpRepository registrationOtpRepository;

    @Autowired
    private TokenHashService tokenHashService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private LoginRateLimiter loginRateLimiter;

    @Autowired
    private AuthService authService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private JavaMailSenderImpl javaMailSender;

    @MockitoSpyBean
    private AuthEmailService authEmailService;

    @BeforeEach
    void resetTestState() {
        reset(javaMailSender, authEmailService);
        loginRateLimiter.clear();
    }

    @AfterEach
    void cleanUpTestUsers() {
        jdbcTemplate.update("DELETE FROM registration_otps");
        jdbcTemplate.update("DELETE FROM users WHERE LOWER(email) <> 'admin@petcare.local'");
    }

    @Test
    void register_createsHashedPendingOtp_sendsVietnameseEmail_andVerifyOtpCreatesUserWith201() throws Exception {
        Map<String, Object> registerPayload = Map.of(
                "email", "Register.Customer@PetCare.local",
                "password", "SecurePass123!",
                "fullName", "Mochi Customer",
                "phone", "0901234567"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerPayload)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("register.customer@petcare.local"))
                .andExpect(jsonPath("$.data.expiresInSeconds").value(600))
                .andExpect(jsonPath("$.data.resendCooldownSeconds").value(60));

        assertThat(userRepository.findByEmailIgnoreCase("register.customer@petcare.local")).isEmpty();

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(authEmailService, timeout(3000)).sendRegistrationOtpEmail(
                eq("register.customer@petcare.local"),
                eq("Mochi Customer"),
                otpCaptor.capture(),
                eq(10L)
        );
        String rawOtp = otpCaptor.getValue();
        assertThat(rawOtp).matches("^\\d{6}$");

        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender, timeout(3000)).send(mailCaptor.capture());
        SimpleMailMessage sentMail = mailCaptor.getValue();
        assertThat(sentMail.getTo()).containsExactly("register.customer@petcare.local");
        assertThat(sentMail.getSubject()).isEqualTo("Mochi Pet - Mã OTP xác thực đăng ký tài khoản");
        assertThat(sentMail.getText()).contains("Mochi Customer", rawOtp, "10 phút");

        RegistrationOtp pending = registrationOtpRepository
                .findFirstByEmailIgnoreCaseAndConsumedAtIsNullOrderByCreatedAtDescIdDesc("register.customer@petcare.local")
                .orElseThrow();
        assertThat(pending.getPasswordHash()).matches("^\\$2[ab]\\$12\\$.*");
        assertThat(passwordEncoder.matches("SecurePass123!", pending.getPasswordHash())).isTrue();
        assertThat(pending.getOtpHash()).hasSize(64)
                .isNotEqualTo(rawOtp)
                .isEqualTo(tokenHashService.sha256Hex("register.customer@petcare.local:" + rawOtp));
        assertThat(pending.getAttemptCount()).isZero();
        assertThat(pending.getResendCount()).isZero();
        assertThat(pending.getConsumedAt()).isNull();

        mockMvc.perform(post("/api/v1/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "REGISTER.CUSTOMER@petcare.local",
                                "otp", rawOtp
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.expiresInSeconds").isNumber())
                .andExpect(jsonPath("$.data.user.email").value("register.customer@petcare.local"))
                .andExpect(jsonPath("$.data.user.fullName").value("Mochi Customer"))
                .andExpect(jsonPath("$.data.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.user.status").value("ACTIVE"));

        User saved = userRepository.findByEmailIgnoreCase("register.customer@petcare.local").orElseThrow();
        assertThat(saved.getEmail()).isEqualTo("register.customer@petcare.local");
        assertThat(saved.getRole()).isEqualTo(UserRole.CUSTOMER);
        assertThat(saved.getPasswordHash()).matches("^\\$2[ab]\\$12\\$.*");
        assertThat(passwordEncoder.matches("SecurePass123!", saved.getPasswordHash())).isTrue();

        RegistrationOtp consumed = registrationOtpRepository.findById(pending.getId()).orElseThrow();
        assertThat(consumed.getConsumedAt()).isNotNull();

        Map<String, Object> duplicatePayload = Map.of(
                "email", "REGISTER.CUSTOMER@petcare.local",
                "password", "AnotherPass123!",
                "fullName", "Duplicate User"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicatePayload)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("EMAIL_EXISTS"));
    }

    @Test
    void registerAndLogin_trimsEmailWhitespaceBeforeValidation_andHits409OnDuplicate() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "  Trimmed.User@PetCare.local  ",
                                "password", "SecurePass123!",
                                "fullName", "Trimmed User"
                        ))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("trimmed.user@petcare.local"));

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(authEmailService, timeout(3000)).sendRegistrationOtpEmail(
                eq("trimmed.user@petcare.local"),
                eq("Trimmed User"),
                otpCaptor.capture(),
                eq(10L)
        );

        mockMvc.perform(post("/api/v1/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "  TRIMMED.USER@petcare.local ",
                                "otp", " " + otpCaptor.getValue() + " "
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.user.email").value("trimmed.user@petcare.local"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "  TRIMMED.USER@petcare.local ",
                                "password", "AnotherPass123!",
                                "fullName", "Duplicate Trimmed User"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("EMAIL_EXISTS"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "  trimmed.user@petcare.local ",
                                "password", "SecurePass123!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.user.email").value("trimmed.user@petcare.local"));

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "  TRIMMED.USER@petcare.local  "
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void verifyOtp_incrementsAttemptCountOnWrongCode_andLocksOutOnFifthFailure() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "bruteforce.user@petcare.local",
                                "password", "SecurePass123!",
                                "fullName", "Brute Force User"
                        ))))
                .andExpect(status().isAccepted());

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(authEmailService, timeout(3000)).sendRegistrationOtpEmail(
                eq("bruteforce.user@petcare.local"),
                eq("Brute Force User"),
                otpCaptor.capture(),
                eq(10L)
        );
        String realOtp = otpCaptor.getValue();
        String wrongOtp = "000000".equals(realOtp) ? "999999" : "000000";

        RegistrationOtp pending = registrationOtpRepository
                .findFirstByEmailIgnoreCaseAndConsumedAtIsNullOrderByCreatedAtDescIdDesc("bruteforce.user@petcare.local")
                .orElseThrow();

        for (int attempt = 1; attempt <= 4; attempt++) {
            mockMvc.perform(post("/api/v1/auth/register/verify-otp")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", "bruteforce.user@petcare.local",
                                    "otp", wrongOtp
                            ))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

            RegistrationOtp updated = registrationOtpRepository.findById(pending.getId()).orElseThrow();
            assertThat(updated.getAttemptCount()).isEqualTo(attempt);
            assertThat(updated.getConsumedAt()).isNull();
        }

        mockMvc.perform(post("/api/v1/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "bruteforce.user@petcare.local",
                                "otp", wrongOtp
                        ))))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("RATE_LIMITED"));

        RegistrationOtp lockedOut = registrationOtpRepository.findById(pending.getId()).orElseThrow();
        assertThat(lockedOut.getAttemptCount()).isEqualTo(5);
        assertThat(lockedOut.getConsumedAt()).isNotNull();

        mockMvc.perform(post("/api/v1/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "bruteforce.user@petcare.local",
                                "otp", realOtp
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("TOKEN_INVALID"));

        assertThat(userRepository.findByEmailIgnoreCase("bruteforce.user@petcare.local")).isEmpty();
    }

    @Test
    void verifyOtp_rejectsExpiredOtpWithTokenInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "expired.otp@petcare.local",
                                "password", "SecurePass123!",
                                "fullName", "Expired OTP User"
                        ))))
                .andExpect(status().isAccepted());

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(authEmailService, timeout(3000)).sendRegistrationOtpEmail(
                eq("expired.otp@petcare.local"),
                eq("Expired OTP User"),
                otpCaptor.capture(),
                eq(10L)
        );

        jdbcTemplate.update(
                "UPDATE registration_otps SET expires_at = NOW() - INTERVAL '1 minute' WHERE LOWER(email) = ?",
                "expired.otp@petcare.local"
        );

        mockMvc.perform(post("/api/v1/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "expired.otp@petcare.local",
                                "otp", otpCaptor.getValue()
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("TOKEN_INVALID"));

        assertThat(userRepository.findByEmailIgnoreCase("expired.otp@petcare.local")).isEmpty();
    }

    @Test
    void resendOtp_enforcesCooldown_rotatesOtpInvalidatingOldOtp_andEnforcesMaxResends() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "unknown.pending@petcare.local"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "resend.user@petcare.local",
                                "password", "SecurePass123!",
                                "fullName", "Resend User"
                        ))))
                .andExpect(status().isAccepted());

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(authEmailService, timeout(3000)).sendRegistrationOtpEmail(
                eq("resend.user@petcare.local"),
                eq("Resend User"),
                otpCaptor.capture(),
                eq(10L)
        );
        String firstOtp = otpCaptor.getValue();

        // Repeated /register within 60s cooldown returns 429 RATE_LIMITED
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "resend.user@petcare.local",
                                "password", "SecurePass123!",
                                "fullName", "Resend User"
                        ))))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("RATE_LIMITED"));

        // Immediate resend within 60s cooldown returns 429 RATE_LIMITED
        mockMvc.perform(post("/api/v1/auth/register/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "resend.user@petcare.local"
                        ))))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("RATE_LIMITED"));

        jdbcTemplate.update(
                "UPDATE registration_otps SET last_sent_at = NOW() - INTERVAL '65 seconds' WHERE LOWER(email) = ?",
                "resend.user@petcare.local"
        );

        mockMvc.perform(post("/api/v1/auth/register/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "RESEND.USER@petcare.local"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("resend.user@petcare.local"))
                .andExpect(jsonPath("$.data.expiresInSeconds").value(600))
                .andExpect(jsonPath("$.data.resendCooldownSeconds").value(60));

        verify(authEmailService, timeout(3000).times(2)).sendRegistrationOtpEmail(
                eq("resend.user@petcare.local"),
                eq("Resend User"),
                otpCaptor.capture(),
                eq(10L)
        );
        String secondOtp = otpCaptor.getValue();

        RegistrationOtp rotated = registrationOtpRepository
                .findFirstByEmailIgnoreCaseAndConsumedAtIsNullOrderByCreatedAtDescIdDesc("resend.user@petcare.local")
                .orElseThrow();
        assertThat(rotated.getResendCount()).isEqualTo(1);
        assertThat(rotated.getAttemptCount()).isZero();

        if (!firstOtp.equals(secondOtp)) {
            mockMvc.perform(post("/api/v1/auth/register/verify-otp")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", "resend.user@petcare.local",
                                    "otp", firstOtp
                            ))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }

        mockMvc.perform(post("/api/v1/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "resend.user@petcare.local",
                                "otp", secondOtp
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));

        // Max resend limit (5) returns 429 RATE_LIMITED
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "maxresend.user@petcare.local",
                                "password", "SecurePass123!",
                                "fullName", "Max Resend User"
                        ))))
                .andExpect(status().isAccepted());

        jdbcTemplate.update(
                """
                UPDATE registration_otps
                SET resend_count = 5, last_sent_at = NOW() - INTERVAL '65 seconds'
                WHERE LOWER(email) = ?
                """,
                "maxresend.user@petcare.local"
        );

        mockMvc.perform(post("/api/v1/auth/register/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "maxresend.user@petcare.local"
                        ))))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("RATE_LIMITED"));
    }

    @Test
    void verifyOtp_concurrentRequestsWithSameOtp_allowsOnlyOneSuccess() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "conc.otp@petcare.local",
                                "password", "SecurePass123!",
                                "fullName", "Concurrent OTP User"
                        ))))
                .andExpect(status().isAccepted());

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(authEmailService, timeout(3000)).sendRegistrationOtpEmail(
                eq("conc.otp@petcare.local"),
                eq("Concurrent OTP User"),
                otpCaptor.capture(),
                eq(10L)
        );
        String payload = objectMapper.writeValueAsString(Map.of(
                "email", "conc.otp@petcare.local",
                "otp", otpCaptor.getValue()
        ));

        List<Integer> statuses = runConcurrently(4, () -> mockMvc.perform(post("/api/v1/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andReturn()
                .getResponse()
                .getStatus());

        assertThat(statuses.stream().filter(s -> s == 201).count()).isEqualTo(1);
        assertThat(statuses.stream().filter(s -> s == 400).count()).isEqualTo(3);
        assertThat(userRepository.findByEmailIgnoreCase("conc.otp@petcare.local")).isPresent();
    }

    @Test
    void register_dispatchesOtpEmailOnlyAfterCommit_andSkipsOnRollback() {
        transactionTemplate.executeWithoutResult(status -> {
            authService.register(new RegisterRequest(
                    "rollback.otp@petcare.local",
                    "SecurePass123!",
                    "Rollback User",
                    null
            ));
            status.setRollbackOnly();
        });

        verify(authEmailService, after(300).never()).sendRegistrationOtpEmail(
                anyString(), anyString(), anyString(), anyLong()
        );
        assertThat(registrationOtpRepository
                .findFirstByEmailIgnoreCaseAndConsumedAtIsNullOrderByCreatedAtDescIdDesc("rollback.otp@petcare.local"))
                .isEmpty();
    }

    @Test
    void login_returnsTokens_andVerifyRefreshTokenStoredOnlyAsSha256HashInDb() throws Exception {
        createUser("login.user@petcare.local", "LoginPass123!", UserRole.CUSTOMER, UserStatus.ACTIVE);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "LOGIN.USER@petcare.local",
                                "password", "LoginPass123!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.expiresInSeconds").value(900))
                .andExpect(jsonPath("$.data.user.email").value("login.user@petcare.local"))
                .andExpect(jsonPath("$.data.user.role").value("CUSTOMER"))
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
        String rawRefreshToken = data.get("refreshToken").asText();
        String expectedHash = tokenHashService.sha256Hex(rawRefreshToken);

        assertThat(refreshTokenRepository.findByTokenHash(rawRefreshToken)).isEmpty();
        RefreshToken stored = refreshTokenRepository.findByTokenHash(expectedHash).orElseThrow();
        assertThat(stored.getTokenHash()).hasSize(64).isEqualTo(expectedHash);
        assertThat(stored.isRevoked()).isFalse();
        assertThat(stored.getExpiresAt()).isAfter(Instant.now());
    }

    @Test
    void refresh_rotatesToken_andRejectsReusedOldTokenWith401() throws Exception {
        createUser("refresh.user@petcare.local", "RefreshPass123!", UserRole.CUSTOMER, UserStatus.ACTIVE);

        JsonNode loginData = loginAndExtractData("refresh.user@petcare.local", "RefreshPass123!");
        String oldRefreshToken = loginData.get("refreshToken").asText();

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", oldRefreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();

        String newRefreshToken = objectMapper.readTree(refreshResult.getResponse().getContentAsString())
                .get("data").get("refreshToken").asText();
        assertThat(newRefreshToken).isNotEqualTo(oldRefreshToken);

        RefreshToken oldEntity = refreshTokenRepository
                .findByTokenHash(tokenHashService.sha256Hex(oldRefreshToken))
                .orElseThrow();
        assertThat(oldEntity.isRevoked()).isTrue();

        RefreshToken newEntity = refreshTokenRepository
                .findByTokenHash(tokenHashService.sha256Hex(newRefreshToken))
                .orElseThrow();
        assertThat(newEntity.isRevoked()).isFalse();

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", oldRefreshToken))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("TOKEN_INVALID"));
    }

    @Test
    void lockedUser_cannotLoginOrRefresh_returns403() throws Exception {
        User user = createUser("locked.user@petcare.local", "LockedPass123!", UserRole.CUSTOMER, UserStatus.ACTIVE);
        JsonNode loginData = loginAndExtractData("locked.user@petcare.local", "LockedPass123!");
        String accessToken = loginData.get("accessToken").asText();
        String refreshToken = loginData.get("refreshToken").asText();

        user.setStatus(UserStatus.LOCKED);
        userRepository.saveAndFlush(user);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "locked.user@petcare.local",
                                "password", "LockedPass123!"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_LOCKED"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_LOCKED"));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_LOCKED"));
    }

    @Test
    void forgotAndResetPassword_storesHashedToken_rejectsReuseOrExpired_andUnknownEmailReturns200() throws Exception {
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "nobody@petcare.local"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(javaMailSender, never()).send(any(SimpleMailMessage.class));

        User user = createUser("reset.user@petcare.local", "OldResetPass123!", UserRole.CUSTOMER, UserStatus.ACTIVE);
        JsonNode loginData = loginAndExtractData("reset.user@petcare.local", "OldResetPass123!");
        String existingRefreshToken = loginData.get("refreshToken").asText();

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "RESET.USER@petcare.local"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender, timeout(3000)).send(messageCaptor.capture());

        SimpleMailMessage sentMail = messageCaptor.getValue();
        assertThat(sentMail.getTo()).containsExactly("reset.user@petcare.local");
        String mailText = sentMail.getText();
        assertThat(mailText).isNotNull();

        Matcher matcher = RESET_TOKEN_PATTERN.matcher(mailText);
        assertThat(matcher.find()).isTrue();
        String rawResetToken = matcher.group(1);

        assertThat(passwordResetTokenRepository.findByTokenHash(rawResetToken)).isEmpty();
        PasswordResetToken storedToken = passwordResetTokenRepository
                .findByTokenHash(tokenHashService.sha256Hex(rawResetToken))
                .orElseThrow();
        assertThat(storedToken.getUsedAt()).isNull();

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", rawResetToken,
                                "newPassword", "NewResetPass123!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        PasswordResetToken usedToken = passwordResetTokenRepository
                .findByTokenHash(tokenHashService.sha256Hex(rawResetToken))
                .orElseThrow();
        assertThat(usedToken.getUsedAt()).isNotNull();

        RefreshToken revokedRefresh = refreshTokenRepository
                .findByTokenHash(tokenHashService.sha256Hex(existingRefreshToken))
                .orElseThrow();
        assertThat(revokedRefresh.isRevoked()).isTrue();

        // Reuse of already used reset token must fail with 400 TOKEN_INVALID
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", rawResetToken,
                                "newPassword", "AnotherPass123!"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("TOKEN_INVALID"));

        // Expired reset token must fail with 400 TOKEN_INVALID
        String expiredRawToken = tokenHashService.generateOpaqueToken();
        PasswordResetToken expiredToken = new PasswordResetToken();
        expiredToken.setUser(user);
        expiredToken.setTokenHash(tokenHashService.sha256Hex(expiredRawToken));
        expiredToken.setExpiresAt(Instant.now().minus(5, ChronoUnit.MINUTES));
        passwordResetTokenRepository.saveAndFlush(expiredToken);

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", expiredRawToken,
                                "newPassword", "ExpiredAttempt123!"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("TOKEN_INVALID"));

        // New password works for login
        loginAndExtractData("reset.user@petcare.local", "NewResetPass123!");
    }

    @Test
    void changePassword_verifiesOldPassword_andRevokesExistingRefreshTokens() throws Exception {
        createUser("changepw.user@petcare.local", "OldPass123!", UserRole.CUSTOMER, UserStatus.ACTIVE);
        JsonNode loginData = loginAndExtractData("changepw.user@petcare.local", "OldPass123!");
        String accessToken = loginData.get("accessToken").asText();
        String refreshToken = loginData.get("refreshToken").asText();

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "WrongOldPass123!",
                                "newPassword", "BrandNewPass123!"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "OldPass123!",
                                "newPassword", "BrandNewPass123!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        RefreshToken oldRefresh = refreshTokenRepository
                .findByTokenHash(tokenHashService.sha256Hex(refreshToken))
                .orElseThrow();
        assertThat(oldRefresh.isRevoked()).isTrue();

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("TOKEN_INVALID"));

        loginAndExtractData("changepw.user@petcare.local", "BrandNewPass123!");
    }

    @Test
    void loginRateLimit_exceedsThreshold_returns429() throws Exception {
        createUser("ratelimit.user@petcare.local", "RatePass123!", UserRole.CUSTOMER, UserStatus.ACTIVE);

        String payload = objectMapper.writeValueAsString(Map.of(
                "email", "ratelimit.user@petcare.local",
                "password", "WrongPass123!"
        ));

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .with(req -> {
                                req.setRemoteAddr("198.51.100.10");
                                return req;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.10");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("RATE_LIMITED"));
    }

    @Test
    void securityHandlersAndLogout_enforceJsonErrorEnvelopesAndTokenRevocation() throws Exception {
        // CORS preflight allows configured origin http://localhost:5173
        mockMvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        // Unauthenticated call to protected endpoint returns 401 ApiResponse JSON
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", "dummy"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        // Non-admin user calling /api/v1/admin/** returns 403 ApiResponse JSON
        createUser("rbac.customer@petcare.local", "RbacPass123!", UserRole.CUSTOMER, UserStatus.ACTIVE);
        JsonNode loginData = loginAndExtractData("rbac.customer@petcare.local", "RbacPass123!");
        String accessToken = loginData.get("accessToken").asText();
        String refreshToken = loginData.get("refreshToken").asText();

        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // Logout revokes submitted refresh token hash
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        RefreshToken revoked = refreshTokenRepository
                .findByTokenHash(tokenHashService.sha256Hex(refreshToken))
                .orElseThrow();
        assertThat(revoked.isRevoked()).isTrue();
    }

    @Test
    void refresh_concurrentRequestsWithSameToken_allowsOnlyOneSuccess() throws Exception {
        createUser("concurrent.refresh@petcare.local", "ConcPass123!", UserRole.CUSTOMER, UserStatus.ACTIVE);
        JsonNode loginData = loginAndExtractData("concurrent.refresh@petcare.local", "ConcPass123!");
        String refreshToken = loginData.get("refreshToken").asText();
        String payload = objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken));

        List<Integer> statuses = runConcurrently(4, () -> mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andReturn()
                .getResponse()
                .getStatus());

        assertThat(statuses.stream().filter(s -> s == 200).count()).isEqualTo(1);
        assertThat(statuses.stream().filter(s -> s == 401).count()).isEqualTo(3);
    }

    @Test
    void resetPassword_concurrentRequestsWithSameToken_allowsOnlyOneSuccess() throws Exception {
        User user = createUser("concurrent.reset@petcare.local", "ConcReset123!", UserRole.CUSTOMER, UserStatus.ACTIVE);
        String rawResetToken = tokenHashService.generateOpaqueToken();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(tokenHashService.sha256Hex(rawResetToken));
        resetToken.setExpiresAt(Instant.now().plus(30, ChronoUnit.MINUTES));
        passwordResetTokenRepository.saveAndFlush(resetToken);

        String payload = objectMapper.writeValueAsString(Map.of(
                "token", rawResetToken,
                "newPassword", "UpdatedConc123!"
        ));

        List<Integer> statuses = runConcurrently(4, () -> mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andReturn()
                .getResponse()
                .getStatus());

        assertThat(statuses.stream().filter(s -> s == 200).count()).isEqualTo(1);
        assertThat(statuses.stream().filter(s -> s == 400).count()).isEqualTo(3);
    }

    @Test
    void forgotPassword_dispatchesEmailOnlyAfterCommit_andSkipsOnRollback() throws Exception {
        createUser("aftercommit@petcare.local", "CommitPass123!", UserRole.CUSTOMER, UserStatus.ACTIVE);

        // 1. Rolled-back transaction must never dispatch the reset email
        transactionTemplate.executeWithoutResult(status -> {
            authService.forgotPassword(new ForgotPasswordRequest("aftercommit@petcare.local"));
            status.setRollbackOnly();
        });
        verify(javaMailSender, after(300).never()).send(any(SimpleMailMessage.class));

        // 2. Committed transaction makes token visible in PostgreSQL before async email sends
        AtomicBoolean tokenVisibleOnAsyncSend = new AtomicBoolean(false);
        CountDownLatch answerDone = new CountDownLatch(1);
        doAnswer(invocation -> {
            try {
                SimpleMailMessage msg = invocation.getArgument(0);
                Matcher matcher = RESET_TOKEN_PATTERN.matcher(msg.getText());
                if (matcher.find()) {
                    String hash = tokenHashService.sha256Hex(matcher.group(1));
                    tokenVisibleOnAsyncSend.set(passwordResetTokenRepository.findByTokenHash(hash).isPresent());
                }
                return null;
            } finally {
                answerDone.countDown();
            }
        }).when(javaMailSender).send(any(SimpleMailMessage.class));

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "aftercommit@petcare.local"))))
                .andExpect(status().isOk());

        verify(javaMailSender, timeout(3000)).send(any(SimpleMailMessage.class));
        assertThat(answerDone.await(3, TimeUnit.SECONDS)).isTrue();
        assertThat(tokenVisibleOnAsyncSend.get()).isTrue();
    }

    private List<Integer> runConcurrently(int threadCount, Callable<Integer> task) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
                    return task.call();
                }));
            }
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<Integer> results = new ArrayList<>(threadCount);
            for (Future<Integer> future : futures) {
                results.add(future.get(10, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private User createUser(String email, String rawPassword, UserRole role, UserStatus status) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setFullName("Test User");
        user.setRole(role);
        user.setStatus(status);
        return userRepository.saveAndFlush(user);
    }

    private JsonNode loginAndExtractData(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
    }
}
