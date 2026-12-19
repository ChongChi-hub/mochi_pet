package com.petcare.booking.dto;

import java.time.Instant;
import java.util.List;

/**
 * Single bookable start time slot with the list of groomers free for the full duration.
 */
public record AvailabilitySlotResponse(
        Instant startTime,
        Instant endTime,
        String label,
        List<GroomerOptionResponse> availableGroomers
) {
}
