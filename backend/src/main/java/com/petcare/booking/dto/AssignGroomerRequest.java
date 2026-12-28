package com.petcare.booking.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Admin request payload to reassign a booking to an active groomer.
 */
public record AssignGroomerRequest(
        @NotNull(message = "Mã nhân viên chăm sóc không được để trống") Long groomerId
) {
}
