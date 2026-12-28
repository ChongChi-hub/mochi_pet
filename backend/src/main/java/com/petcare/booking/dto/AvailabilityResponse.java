package com.petcare.booking.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Daily booking availability slots and active groomer directory for a service and optional pet/groomer filter.
 */
public record AvailabilityResponse(
        LocalDate date,
        Long serviceId,
        int durationMinutes,
        List<AvailabilitySlotResponse> slots,
        List<GroomerOptionResponse> groomers
) {
    public AvailabilityResponse(
            LocalDate date,
            Long serviceId,
            int durationMinutes,
            List<AvailabilitySlotResponse> slots
    ) {
        this(date, serviceId, durationMinutes, slots, List.of());
    }
}
