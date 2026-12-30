package com.petcare.catalog.dto;

import java.util.List;

/**
 * Response returned when toggling or removing a product from customer wishlist.
 */
public record WishlistToggleResponse(
        boolean wishlisted,
        List<Long> productIds
) {
}
