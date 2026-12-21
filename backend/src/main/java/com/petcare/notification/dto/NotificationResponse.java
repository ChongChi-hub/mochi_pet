package com.petcare.notification.dto;

import com.petcare.notification.domain.Notification;
import com.petcare.notification.domain.NotificationType;
import java.time.Instant;

/**
 * Response representation of an in-app user notification.
 */
public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String content,
        String link,
        boolean read,
        Instant createdAt
) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getContent(),
                notification.getLink(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
