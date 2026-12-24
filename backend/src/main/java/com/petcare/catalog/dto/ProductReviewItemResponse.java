package com.petcare.catalog.dto;

import com.petcare.catalog.domain.ProductReview;
import java.time.Instant;

/**
 * Single customer review entry returned for a product detail page, including optional Admin reply.
 */
public record ProductReviewItemResponse(
        Long id,
        String customerName,
        int rating,
        String comment,
        boolean verifiedPurchase,
        boolean mine,
        String adminReply,
        String adminReplyAuthorName,
        Instant adminRepliedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProductReviewItemResponse from(ProductReview review, Long viewerUserId) {
        Long authorId = review.getCustomer().getId();
        boolean isMine = viewerUserId != null && viewerUserId.equals(authorId);
        String adminAuthor = review.getAdminRepliedBy() != null
                ? review.getAdminRepliedBy().getFullName()
                : null;
        return new ProductReviewItemResponse(
                review.getId(),
                review.getCustomer().getFullName(),
                review.getRating(),
                review.getComment(),
                review.isVerifiedPurchase(),
                isMine,
                review.getAdminReply(),
                adminAuthor,
                review.getAdminRepliedAt(),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
