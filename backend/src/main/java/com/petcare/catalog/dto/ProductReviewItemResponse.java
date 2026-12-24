package com.petcare.catalog.dto;

import com.petcare.catalog.domain.ProductReview;
import java.time.Instant;

/**
 * Single customer review entry returned for a product detail page.
 */
public record ProductReviewItemResponse(
        Long id,
        String customerName,
        int rating,
        String comment,
        boolean verifiedPurchase,
        boolean mine,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProductReviewItemResponse from(ProductReview review, Long viewerUserId) {
        Long authorId = review.getCustomer().getId();
        boolean isMine = viewerUserId != null && viewerUserId.equals(authorId);
        return new ProductReviewItemResponse(
                review.getId(),
                review.getCustomer().getFullName(),
                review.getRating(),
                review.getComment(),
                review.isVerifiedPurchase(),
                isMine,
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
