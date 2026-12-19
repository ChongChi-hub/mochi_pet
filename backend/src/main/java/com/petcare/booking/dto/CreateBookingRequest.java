package com.petcare.booking.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Customer request payload to create a new spa/grooming/hotel booking.
 */
public record CreateBookingRequest(
        @NotNull Long petId,
        @NotNull Long serviceId,
        @NotNull Instant startTime,
        Long groomerId,
        @Size(max = 1000) String note
) {
}
