package com.petcare.booking.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Admin request payload to reassign a booking to an active groomer.
 */
public record AssignGroomerRequest(
        @NotNull Long groomerId
) {
}
