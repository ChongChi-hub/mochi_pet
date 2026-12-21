package com.petcare.pet.service;

import com.petcare.pet.domain.VaccinationType;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Asynchronous email dispatcher for pet vaccination and deworming reminders.
 */
@Service
public class ReminderEmailService {

    private static final Logger log = LoggerFactory.getLogger(ReminderEmailService.class);
    private static final DateTimeFormatter VN_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String frontendBaseUrl;

    public ReminderEmailService(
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

    /**
     * Sends a Vietnamese vaccination or deworming reminder email asynchronously via {@link JavaMailSender}.
     */
    @Async
    public CompletableFuture<Void> sendVaccinationReminderEmail(
            String toEmail,
            String ownerName,
            String petName,
            Long petId,
            String vaccineName,
            VaccinationType type,
            LocalDate nextDueAt,
            long daysRemaining
    ) {
        String typeLabel = type == VaccinationType.DEWORMING ? "tẩy giun" : "tiêm phòng";
        String greetingName = (ownerName != null && !ownerName.isBlank()) ? ownerName.trim() : "bạn";
        String dueDateText = nextDueAt != null ? nextDueAt.format(VN_DATE_FORMATTER) : "";
        String timingText = formatTimingText(daysRemaining);
        String petUrl = frontendBaseUrl + "/pets/" + petId;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(toEmail);
        message.setSubject("Mochi Pet - Nhắc lịch " + typeLabel + " cho bé " + petName);
        message.setText("""
                Xin chào %s,

                Mochi Pet nhắc bạn lịch %s định kỳ cho bé %s:
                - Tên mũi/thuốc: %s
                - Ngày đến hạn: %s (%s)

                Xem chi tiết hồ sơ sức khỏe và lịch hẹn của bé tại:
                %s

                Trân trọng,
                Đội ngũ Mochi Pet
                """.formatted(greetingName, typeLabel, petName, vaccineName, dueDateText, timingText, petUrl));

        try {
            mailSender.send(message);
            log.info("Dispatched vaccination reminder email to={} petId={} vaccine={}", toEmail, petId, vaccineName);
            return CompletableFuture.completedFuture(null);
        } catch (RuntimeException ex) {
            log.error("Failed to dispatch vaccination reminder email to={} petId={}", toEmail, petId, ex);
            return CompletableFuture.failedFuture(ex);
        }
    }

    private static String formatTimingText(long daysRemaining) {
        if (daysRemaining == 0) {
            return "hôm nay là ngày đến hạn";
        }
        if (daysRemaining > 0) {
            return "còn " + daysRemaining + " ngày nữa đến hạn";
        }
        return "đã quá hạn " + Math.abs(daysRemaining) + " ngày";
    }
}
