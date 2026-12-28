package com.petcare.catalog.dto;

import com.petcare.catalog.domain.ProductReview;
import java.time.Instant;

/**
 * Admin review management view combining product info, customer review, and Admin reply.
 */
public record AdminProductReviewResponse(
        Long id,
        Long productId,
        String productName,
        String productSlug,
        String customerName,
        int rating,
        String comment,
        boolean verifiedPurchase,
        String adminReply,
        String adminReplyAuthorName,
        Instant adminRepliedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdminProductReviewResponse from(ProductReview review, String adminReplyAuthorName) {
        return new AdminProductReviewResponse(
                review.getId(),
                review.getProduct().getId(),
                review.getProduct().getName(),
                review.getProduct().getSlug(),
                review.getAuthorName(),
                review.getRating(),
                review.getComment(),
                review.isVerifiedPurchase(),
                review.getAdminReply(),
                adminReplyAuthorName,
                review.getAdminRepliedAt(),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
