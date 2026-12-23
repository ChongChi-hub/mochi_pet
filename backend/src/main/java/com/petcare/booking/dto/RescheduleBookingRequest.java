package com.petcare.booking.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Customer request payload to reschedule an existing booking to a new start time and optional groomer.
 */
public record RescheduleBookingRequest(
        @NotNull(message = "Vui lòng chọn thời gian bắt đầu mới") Instant startTime,
        Long groomerId
) {
}
