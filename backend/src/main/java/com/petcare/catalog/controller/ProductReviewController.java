package com.petcare.catalog.controller;

import com.petcare.catalog.dto.CreateProductReviewRequest;
import com.petcare.catalog.dto.ProductReviewSummaryResponse;
import com.petcare.catalog.service.ProductReviewService;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public read & customer review submission endpoints for catalog products.
 */
@RestController
@RequestMapping("/api/v1/products/{slug}/reviews")
public class ProductReviewController {

    private final ProductReviewService productReviewService;

    public ProductReviewController(ProductReviewService productReviewService) {
        this.productReviewService = productReviewService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ProductReviewSummaryResponse>> getReviews(
            @PathVariable String slug,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(productReviewService.getProductReviews(slug, principal)));
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<ProductReviewSummaryResponse>> submitReview(
            @PathVariable String slug,
            @Valid @RequestBody CreateProductReviewRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(productReviewService.submitReview(slug, request, principal)));
    }
}
