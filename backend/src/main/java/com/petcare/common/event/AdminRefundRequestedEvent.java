package com.petcare.common.event;

import com.petcare.common.domain.NotificationType;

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
