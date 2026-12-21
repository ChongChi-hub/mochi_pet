package com.petcare.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Asynchronous email dispatcher for authentication workflows.
 */
@Service
public class AuthEmailService {

    private static final Logger log = LoggerFactory.getLogger(AuthEmailService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String frontendBaseUrl;

    public AuthEmailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from:no-reply@petcare.local}") String fromAddress,
            @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.frontendBaseUrl = frontendBaseUrl.endsWith("/")
                ? frontendBaseUrl.substring(0, frontendBaseUrl.length() - 1)
                : frontendBaseUrl;
    }

    @Async
    public void sendPasswordResetEmail(String toEmail, String rawResetToken) {
        String resetLink = frontendBaseUrl + "/reset-password?token=" + rawResetToken;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(toEmail);
        message.setSubject("Mochi Pet - Đặt lại mật khẩu");
        message.setText("""
                You requested a password reset for your Mochi Pet account.
                Click the link below to reset your password (valid for 30 minutes):

                %s

                If you did not request this, you can safely ignore this email.
                """.formatted(resetLink));

        try {
            mailSender.send(message);
            log.info("Dispatched password reset email to={}", toEmail);
        } catch (MailException ex) {
            log.error("Failed to dispatch password reset email to={}", toEmail, ex);
        }
    }

    @Async
    public void sendRegistrationOtpEmail(String toEmail, String fullName, String rawOtp, long ttlMinutes) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(toEmail);
        message.setSubject("Mochi Pet - Mã OTP xác thực đăng ký tài khoản");
        message.setText("""
                Xin chào %s,

                Mã OTP xác thực đăng ký tài khoản Mochi Pet của bạn là: %s

                Mã có hiệu lực trong %d phút. Vui lòng không chia sẻ mã này cho bất kỳ ai.
                Nếu bạn không thực hiện yêu cầu đăng ký này, bạn có thể bỏ qua email này.
                """.formatted(fullName, rawOtp, ttlMinutes));

        try {
            mailSender.send(message);
            log.info("Dispatched registration OTP email to={}", toEmail);
        } catch (MailException ex) {
            log.error("Failed to dispatch registration OTP email to={}", toEmail, ex);
        }
    }
}
