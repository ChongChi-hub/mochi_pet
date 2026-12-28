package com.petcare.common.event;

import com.petcare.common.domain.BookingStatus;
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
