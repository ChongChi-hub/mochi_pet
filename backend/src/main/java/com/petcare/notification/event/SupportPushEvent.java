package com.petcare.notification.event;

import com.petcare.support.dto.SupportMessageResponse;

/**
 * Internal event emitted after persisting a support ticket message for AFTER_COMMIT WebSocket delivery.
 */
public record SupportPushEvent(
        Long ticketId,
        Long customerId,
        SupportMessageResponse message
) {
}
