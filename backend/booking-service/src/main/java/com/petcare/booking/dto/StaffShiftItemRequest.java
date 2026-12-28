package com.petcare.booking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

/**
 * Single weekly recurring working shift definition for a groomer.
 */
public record StaffShiftItemRequest(
        @NotNull(message = "Thứ trong tuần không được để trống")
        @Min(value = 1, message = "Thứ trong tuần phải từ 1 đến 7")
        @Max(value = 7, message = "Thứ trong tuần phải từ 1 đến 7")
        Integer dayOfWeek,

        @NotNull(message = "Giờ bắt đầu ca không được để trống")
        LocalTime startTime,

        @NotNull(message = "Giờ kết thúc ca không được để trống")
        LocalTime endTime
) {
}
