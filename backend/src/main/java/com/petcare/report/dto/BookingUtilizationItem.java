package com.petcare.report.dto;

/**
 * Groomer capacity and booking utilization metrics over a requested date window.
 */
public record BookingUtilizationItem(
        Long groomerId,
        String groomerName,
        String groomerEmail,
        long bookedMinutes,
        long shiftMinutes,
        long bookingCount,
        long completedCount,
        double utilizationPercent
) {
}
