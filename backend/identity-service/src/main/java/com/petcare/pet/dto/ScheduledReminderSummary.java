package com.petcare.pet.dto;

import com.petcare.pet.domain.Reminder;
import com.petcare.pet.domain.ReminderChannel;
import com.petcare.pet.domain.ReminderStatus;
import java.time.Instant;

/**
 * Summary of an automated email or in-app reminder scheduled for a vaccination due date.
 */
public record ScheduledReminderSummary(
        Long id,
        Instant remindAt,
        ReminderChannel channel,
        ReminderStatus status,
        Instant sentAt
) {
    public static ScheduledReminderSummary from(Reminder reminder) {
        return new ScheduledReminderSummary(
                reminder.getId(),
                reminder.getRemindAt(),
                reminder.getChannel(),
                reminder.getStatus(),
                reminder.getSentAt()
        );
    }
}
