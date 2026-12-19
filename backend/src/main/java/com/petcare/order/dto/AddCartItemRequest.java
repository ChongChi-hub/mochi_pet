package com.petcare.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload to add a product variant to the authenticated customer's cart.
 */
public record AddCartItemRequest(
        @NotNull(message = "variantId is required")
        Long variantId,

        @NotNull(message = "quantity is required")
        @Min(value = 1, message = "quantity must be at least 1")
        Integer quantity
) {
}
