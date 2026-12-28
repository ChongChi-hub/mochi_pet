package com.petcare.catalog.controller;

import com.petcare.catalog.dto.AdminProductReviewResponse;
import com.petcare.catalog.dto.AdminReplyReviewRequest;
import com.petcare.catalog.service.ProductReviewService;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin-only endpoints for reviewing and replying to customer product reviews.
 */
@RestController
@RequestMapping("/api/v1/admin/reviews")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReviewController {

    private final ProductReviewService productReviewService;

    public AdminReviewController(ProductReviewService productReviewService) {
        this.productReviewService = productReviewService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AdminProductReviewResponse>>> listReviews(
            @RequestParam(defaultValue = "false") boolean unrepliedOnly
    ) {
        return ResponseEntity.ok(ApiResponse.ok(productReviewService.listAdminReviews(unrepliedOnly)));
    }

    @PutMapping("/{reviewId}/reply")
    public ResponseEntity<ApiResponse<AdminProductReviewResponse>> replyToReview(
            @PathVariable Long reviewId,
            @Valid @RequestBody AdminReplyReviewRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(productReviewService.replyToReview(reviewId, request, principal)));
    }
}
