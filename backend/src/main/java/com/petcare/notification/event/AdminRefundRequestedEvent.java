package com.petcare.notification.event;

import com.petcare.notification.domain.NotificationType;

/**
 * Domain event published inside an active transaction when all active admins should be alerted
 * about a refund request or updated refund bank details.
 */
public record AdminRefundRequestedEvent(
        NotificationType type,
        String title,
        String content,
        String link
) {
}
