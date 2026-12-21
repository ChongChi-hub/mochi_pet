package com.petcare.notification.event;

import com.petcare.notification.dto.NotificationResponse;

/**
 * Internal event emitted after persisting a notification for AFTER_COMMIT WebSocket delivery.
 */
public record NotificationPushEvent(
        Long userId,
        NotificationResponse notification
) {
}
