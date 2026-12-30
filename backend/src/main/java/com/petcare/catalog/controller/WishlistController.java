package com.petcare.catalog.controller;

import com.petcare.catalog.dto.ProductSummaryResponse;
import com.petcare.catalog.dto.WishlistToggleResponse;
import com.petcare.catalog.service.WishlistService;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer wishlist endpoints for saving and viewing favorite storefront products.
 */
@RestController
@RequestMapping("/api/v1/wishlist")
@PreAuthorize("hasRole('CUSTOMER')")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductSummaryResponse>>> getMyWishlist(
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(wishlistService.getMyWishlist(principal)));
    }

    @GetMapping("/ids")
    public ResponseEntity<ApiResponse<List<Long>>> getMyWishlistIds(
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(wishlistService.getMyWishlistIds(principal)));
    }

    @PostMapping("/{productId}/toggle")
    public ResponseEntity<ApiResponse<WishlistToggleResponse>> toggleWishlist(
            @PathVariable Long productId,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(wishlistService.toggleProduct(productId, principal)));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<ApiResponse<WishlistToggleResponse>> removeWishlist(
            @PathVariable Long productId,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(wishlistService.removeProduct(productId, principal)));
    }
}
