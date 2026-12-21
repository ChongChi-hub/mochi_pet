package com.petcare.report.dto;

/**
 * Top-selling product variant aggregated from confirmed and completed orders.
 */
public record TopProductReportItem(
        Long productId,
        Long variantId,
        String productName,
        String variantName,
        String sku,
        long unitsSold,
        long grossRevenue
) {
}
