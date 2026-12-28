package com.petcare.report.dto;

/**
 * Single period bucket within a revenue time-series report, broken down by payment source.
 */
public record RevenuePointResponse(
        String period,
        long totalRevenue,
        long orderRevenue,
        long bookingDepositRevenue,
        long bookingBalanceRevenue,
        long transactionCount
) {
}
