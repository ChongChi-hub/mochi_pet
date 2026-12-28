package com.petcare.catalog.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Admin/Sales payload for attaching an ordered image URL to a product.
 */
public record AdminProductImageRequest(
        @NotBlank(message = "URL hình ảnh không được để trống")
        String url,

        @Min(value = 0, message = "Thứ tự hiển thị phải lớn hơn hoặc bằng 0")
        Integer sortOrder
) {
}
