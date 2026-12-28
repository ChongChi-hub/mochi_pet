package com.petcare.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Single variant line item for a counter (POS) sale.
 */
public record PosCheckoutItemRequest(
        @NotNull(message = "Vui lòng chọn biến thể sản phẩm")
        Long variantId,

        @Min(value = 1, message = "Số lượng sản phẩm phải lớn hơn hoặc bằng 1")
        int quantity
) {
}
