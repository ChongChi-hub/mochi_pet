package com.petcare.catalog.dto;

import java.util.List;
import java.util.Map;

/**
 * Aggregated star summary and review list for a product.
 */
public record ProductReviewSummaryResponse(
        double averageRating,
        long reviewCount,
        Map<Integer, Long> ratingCounts,
        List<ProductReviewItemResponse> reviews
) {
}
