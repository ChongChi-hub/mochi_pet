package com.petcare.notification.event;

import com.petcare.booking.domain.BookingProgressStep;
import java.time.Instant;

/**
 * Domain event emitted when a spa booking progress step is recorded for AFTER_COMMIT WebSocket delivery.
 */
public record BookingProgressEvent(
        Long customerId,
        String bookingCode,
        Long progressId,
        BookingProgressStep step,
        String note,
        String mediaUrl,
        Long updatedById,
        String updatedByName,
        Instant createdAt
) {
}
