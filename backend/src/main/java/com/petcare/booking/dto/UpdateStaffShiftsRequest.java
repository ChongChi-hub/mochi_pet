package com.petcare.booking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Admin request payload replacing the full weekly shift schedule of a groomer.
 */
public record UpdateStaffShiftsRequest(
        @NotNull(message = "Danh sách ca làm việc không được để trống")
        @Valid
        List<StaffShiftItemRequest> shifts
) {
}
