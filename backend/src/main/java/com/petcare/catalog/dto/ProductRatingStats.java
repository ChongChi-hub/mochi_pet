package com.petcare.catalog.dto;

/**
 * Aggregated star rating metrics for a product (defaults to 5.0 when reviewCount is 0).
 */
public record ProductRatingStats(
        double averageRating,
        long reviewCount
) {
    public static final ProductRatingStats DEFAULT_FIVE_STAR = new ProductRatingStats(5.0d, 0L);

    public static ProductRatingStats fromAggregate(long reviewCount, long ratingSum) {
        if (reviewCount <= 0) {
            return DEFAULT_FIVE_STAR;
        }
        double avg = Math.round(((double) ratingSum / reviewCount) * 10.0d) / 10.0d;
        return new ProductRatingStats(avg, reviewCount);
    }
}
