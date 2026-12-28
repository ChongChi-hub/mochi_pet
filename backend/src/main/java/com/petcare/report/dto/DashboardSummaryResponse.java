package com.petcare.report.dto;

import java.time.LocalDate;

/**
 * High-level KPI summary for the Mochi Pet admin dashboard over a date range in Asia/Ho_Chi_Minh.
 */
public record DashboardSummaryResponse(
        LocalDate from,
        LocalDate to,
        long totalRevenue,
        long orderRevenue,
        long bookingDepositRevenue,
        long bookingBalanceRevenue,
        long refundedAmount,
        long totalOrders,
        long completedOrders,
        long totalBookings,
        long completedBookings,
        long activeCustomers,
        long lowStockCount
) {
}
