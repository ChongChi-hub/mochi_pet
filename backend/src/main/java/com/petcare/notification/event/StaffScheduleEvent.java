package com.petcare.notification.event;

import com.petcare.booking.domain.BookingStatus;
import java.time.Instant;

/**
 * Domain event broadcast to staff schedule subscribers after transaction commit.
 */
public record StaffScheduleEvent(
        String bookingCode,
        Long groomerId,
        BookingStatus status,
        String action,
        Instant occurredAt
) {
}
