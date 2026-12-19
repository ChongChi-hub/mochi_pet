package com.petcare.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload to update the quantity of an existing cart item (0 removes the item).
 */
public record UpdateCartItemRequest(
        @NotNull(message = "quantity is required")
        @Min(value = 0, message = "quantity must be at least 0")
        Integer quantity
) {
}
