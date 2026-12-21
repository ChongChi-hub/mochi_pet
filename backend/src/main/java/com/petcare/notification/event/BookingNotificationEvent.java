package com.petcare.notification.event;

/**
 * Domain event published inside an active transaction when a booking notification should be persisted.
 */
public record BookingNotificationEvent(
        Long userId,
        String title,
        String content,
        String link
) {
}
