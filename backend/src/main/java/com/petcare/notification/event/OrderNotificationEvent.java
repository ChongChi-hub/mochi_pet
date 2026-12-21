package com.petcare.notification.event;

/**
 * Domain event published inside an active transaction when an order notification should be persisted.
 */
public record OrderNotificationEvent(
        Long userId,
        String title,
        String content,
        String link
) {
}
