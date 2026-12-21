package com.petcare.notification.event;

/**
 * Domain event published inside an active transaction when a reminder notification should be persisted.
 */
public record ReminderNotificationEvent(
        Long userId,
        String title,
        String content,
        String link
) {
}
