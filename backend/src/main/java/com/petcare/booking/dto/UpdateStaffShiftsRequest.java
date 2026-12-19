package com.petcare.booking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Admin request payload replacing the full weekly shift schedule of a groomer.
 */
public record UpdateStaffShiftsRequest(
        @NotNull(message = "Shifts list is required")
        @Valid
        List<StaffShiftItemRequest> shifts
) {
}
