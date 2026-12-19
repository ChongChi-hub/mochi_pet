package com.petcare.catalog.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Admin/Sales payload for attaching an ordered image URL to a product.
 */
public record AdminProductImageRequest(
        @NotBlank(message = "Image URL is required")
        String url,

        @Min(value = 0, message = "Sort order must be greater than or equal to 0")
        Integer sortOrder
) {
}
