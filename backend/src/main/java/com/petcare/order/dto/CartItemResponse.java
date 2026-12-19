package com.petcare.order.dto;

/**
 * Single line item view inside {@link CartResponse}.
 */
public record CartItemResponse(
        Long id,
        Long variantId,
        Long productId,
        String productName,
        String productSlug,
        String variantName,
        String sku,
        long unitPrice,
        int quantity,
        int stockQty,
        long lineTotal,
        String imageUrl,
        boolean available
) {
}
