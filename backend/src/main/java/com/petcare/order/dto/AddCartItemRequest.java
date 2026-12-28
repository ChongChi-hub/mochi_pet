package com.petcare.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload to add a product variant to the authenticated customer's cart.
 */
public record AddCartItemRequest(
        @NotNull(message = "Mã phân loại sản phẩm không được để trống")
        Long variantId,

        @NotNull(message = "Số lượng không được để trống")
        @Min(value = 1, message = "Số lượng phải từ 1 trở lên")
        Integer quantity
) {
}
