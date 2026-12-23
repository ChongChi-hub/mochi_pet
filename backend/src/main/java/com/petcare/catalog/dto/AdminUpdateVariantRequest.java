package com.petcare.catalog.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Admin/Sales payload for updating variant metadata and price without bypassing inventory movements.
 */
public record AdminUpdateVariantRequest(
        @NotBlank(message = "Mã SKU không được để trống")
        @Size(max = 80, message = "Mã SKU không được vượt quá 80 ký tự")
        String sku,

        @NotBlank(message = "Tên phân loại không được để trống")
        @Size(max = 120, message = "Tên phân loại không được vượt quá 120 ký tự")
        String name,

        @NotNull(message = "Giá bán không được để trống")
        @Min(value = 0, message = "Giá bán phải lớn hơn hoặc bằng 0")
        Long price
) {
}
