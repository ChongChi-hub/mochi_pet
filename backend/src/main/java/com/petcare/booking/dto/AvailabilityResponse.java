package com.petcare.booking.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Daily booking availability slots for a service and optional pet/groomer filter.
 */
public record AvailabilityResponse(
        LocalDate date,
        Long serviceId,
        int durationMinutes,
        List<AvailabilitySlotResponse> slots
) {
}
