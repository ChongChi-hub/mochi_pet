package com.petcare.report.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Chronologically ordered revenue time-series report across orders and bookings.
 */
public record RevenueReportResponse(
        LocalDate from,
        LocalDate to,
        RevenueGroupBy groupBy,
        long totalRevenue,
        List<RevenuePointResponse> points
) {
}
