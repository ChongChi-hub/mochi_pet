package com.petcare.catalog.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Admin/Sales payload for importing positive stock quantity into a SKU variant.
 */
public record InventoryImportRequest(
        @NotNull(message = "Mã phân loại sản phẩm không được để trống")
        Long variantId,

        @NotNull(message = "Số lượng nhập kho không được để trống")
        @Min(value = 1, message = "Số lượng nhập kho phải lớn hơn 0")
        Integer quantity,

        String note
) {
}
