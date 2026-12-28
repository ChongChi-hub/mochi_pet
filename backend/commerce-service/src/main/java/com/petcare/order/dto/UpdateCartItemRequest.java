package com.petcare.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload to update the quantity of an existing cart item (0 removes the item).
 */
public record UpdateCartItemRequest(
        @NotNull(message = "Số lượng không được để trống")
        @Min(value = 0, message = "Số lượng phải lớn hơn hoặc bằng 0")
        Integer quantity
) {
}
