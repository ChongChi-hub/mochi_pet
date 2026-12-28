package com.petcare.booking.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Customer request payload to create a new spa/grooming/hotel booking.
 */
public record CreateBookingRequest(
        @NotNull(message = "Vui lòng chọn thú cưng") Long petId,
        @NotNull(message = "Vui lòng chọn dịch vụ") Long serviceId,
        @NotNull(message = "Vui lòng chọn thời gian bắt đầu") Instant startTime,
        Long groomerId,
        @Size(max = 1000, message = "Ghi chú không được vượt quá 1000 ký tự") String note
) {
}
