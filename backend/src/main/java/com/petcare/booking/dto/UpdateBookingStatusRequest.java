package com.petcare.booking.dto;

import com.petcare.booking.domain.BookingStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Admin/sales request payload to update booking status (CHECKED_IN or NO_SHOW).
 */
public record UpdateBookingStatusRequest(
        @NotNull(message = "Trạng thái lịch hẹn không được để trống") BookingStatus status
) {
}
