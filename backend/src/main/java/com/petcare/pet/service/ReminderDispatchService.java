package com.petcare.pet.service;

import com.petcare.notification.event.ReminderNotificationEvent;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.domain.PetVaccination;
import com.petcare.pet.domain.Reminder;
import com.petcare.pet.domain.ReminderChannel;
import com.petcare.pet.domain.ReminderStatus;
import com.petcare.pet.domain.VaccinationType;
import com.petcare.pet.repository.ReminderRepository;
import com.petcare.user.domain.User;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Isolates and dispatches due vaccination reminders across email and in-app notification channels.
 */
@Service
public class ReminderDispatchService {

    private static final Logger log = LoggerFactory.getLogger(ReminderDispatchService.class);
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VN_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int MAX_ERROR_MESSAGE_LENGTH = 1000;

    private final ReminderRepository reminderRepository;
    private final ReminderEmailService reminderEmailService;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate requiresNewTxTemplate;

    public ReminderDispatchService(
            ReminderRepository reminderRepository,
            ReminderEmailService reminderEmailService,
            ApplicationEventPublisher eventPublisher,
            PlatformTransactionManager transactionManager
    ) {
        this.reminderRepository = reminderRepository;
        this.reminderEmailService = reminderEmailService;
        this.eventPublisher = eventPublisher;
        this.requiresNewTxTemplate = new TransactionTemplate(transactionManager);
        this.requiresNewTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * Finds due {@code PENDING} reminders up to {@code now} and processes each in its own transaction.
     */
    public int processDueReminders(Instant now) {
        List<Long> candidateIds = reminderRepository
                .findByStatusAndRemindAtLessThanEqualOrderByIdAsc(ReminderStatus.PENDING, now)
                .stream()
                .map(Reminder::getId)
                .toList();

        int sentCount = 0;
        for (Long candidateId : candidateIds) {
            Boolean sent = requiresNewTxTemplate.execute(status -> processSingleReminder(candidateId, now));
            if (Boolean.TRUE.equals(sent)) {
                sentCount++;
            }
        }
        return sentCount;
    }

    private boolean processSingleReminder(Long reminderId, Instant now) {
        Optional<Reminder> optionalReminder = reminderRepository.findByIdForUpdateWithDetails(reminderId);
        if (optionalReminder.isEmpty()) {
            return false;
        }
        Reminder reminder = optionalReminder.get();
        if (reminder.getStatus() != ReminderStatus.PENDING) {
            return false;
        }

        Pet pet = reminder.getPet();
        if (pet.getDeletedAt() != null) {
            reminder.setStatus(ReminderStatus.CANCELLED);
            reminderRepository.save(reminder);
            return false;
        }

        User user = reminder.getUser();
        PetVaccination vaccination = reminder.getVaccination();
        LocalDate todayVn = now.atZone(VN_ZONE).toLocalDate();
        LocalDate nextDueAt = vaccination.getNextDueAt();
        long daysRemaining = nextDueAt != null ? ChronoUnit.DAYS.between(todayVn, nextDueAt) : 0L;

        String link = "/pets/" + pet.getId();
        String typeLabel = vaccination.getType() == VaccinationType.DEWORMING ? "tẩy giun" : "tiêm phòng";

        if (reminder.getChannel() == ReminderChannel.IN_APP) {
            String title = "Nhắc lịch " + typeLabel + " cho bé " + pet.getName();
            String dueDateText = nextDueAt != null ? nextDueAt.format(VN_DATE_FORMATTER) : "";
            String timingText = formatTimingText(daysRemaining);
            String content = "Bé " + pet.getName() + " có lịch " + typeLabel + " \""
                    + vaccination.getVaccineName() + "\" vào ngày " + dueDateText + " (" + timingText + ").";
            eventPublisher.publishEvent(new ReminderNotificationEvent(user.getId(), title, content, link));
            reminder.setStatus(ReminderStatus.SENT);
            reminder.setSentAt(now);
            reminder.setErrorMessage(null);
            reminderRepository.save(reminder);
            return true;
        }

        try {
            reminderEmailService.sendVaccinationReminderEmail(
                    user.getEmail(),
                    user.getFullName(),
                    pet.getName(),
                    pet.getId(),
                    vaccination.getVaccineName(),
                    vaccination.getType(),
                    nextDueAt,
                    daysRemaining
            ).get();
            reminder.setStatus(ReminderStatus.SENT);
            reminder.setSentAt(now);
            reminder.setErrorMessage(null);
            reminderRepository.save(reminder);
            return true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            markFailed(reminder, ex);
            return false;
        } catch (ExecutionException | RuntimeException ex) {
            Throwable cause = ex instanceof ExecutionException && ex.getCause() != null ? ex.getCause() : ex;
            markFailed(reminder, cause);
            return false;
        }
    }

    private void markFailed(Reminder reminder, Throwable cause) {
        log.warn("Failed dispatching email reminder id={} reason={}", reminder.getId(), cause.getMessage());
        reminder.setStatus(ReminderStatus.FAILED);
        reminder.setErrorMessage(truncateErrorMessage(cause));
        reminderRepository.save(reminder);
    }

    private static String truncateErrorMessage(Throwable error) {
        String message = error.getMessage();
        if (message == null || message.isBlank()) {
            message = error.getClass().getSimpleName();
        }
        return message.length() > MAX_ERROR_MESSAGE_LENGTH
                ? message.substring(0, MAX_ERROR_MESSAGE_LENGTH)
                : message;
    }

    private static String formatTimingText(long daysRemaining) {
        if (daysRemaining == 0) {
            return "hôm nay";
        }
        if (daysRemaining > 0) {
            return "còn " + daysRemaining + " ngày nữa";
        }
        return "đã quá hạn " + Math.abs(daysRemaining) + " ngày";
    }
}
