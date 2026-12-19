package com.petcare.booking.dto;

import com.petcare.booking.domain.StaffShift;
import java.time.LocalTime;

/**
 * Persisted weekly shift representation for a groomer.
 */
public record StaffShiftResponse(
        Long id,
        Long staffId,
        Integer dayOfWeek,
        LocalTime startTime,
        LocalTime endTime
) {
    public static StaffShiftResponse from(StaffShift shift) {
        return new StaffShiftResponse(
                shift.getId(),
                shift.getStaff().getId(),
                shift.getDayOfWeek().intValue(),
                shift.getStartTime(),
                shift.getEndTime()
        );
    }
}
