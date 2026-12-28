package com.petcare.report.dto;

/**
 * Low-stock product variant entry used by admin and sales inventory alerts.
 */
public record LowStockReportItem(
        Long variantId,
        Long productId,
        String productName,
        String productSlug,
        String variantName,
        String sku,
        int stockQty,
        long price,
        String productStatus
) {
}
