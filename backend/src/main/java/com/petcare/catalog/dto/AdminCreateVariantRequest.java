package com.petcare.catalog.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Admin/Sales payload for adding a new SKU variant to an existing product.
 */
public record AdminCreateVariantRequest(
        @NotBlank(message = "SKU is required")
        @Size(max = 80, message = "SKU must not exceed 80 characters")
        String sku,

        @NotBlank(message = "Variant name is required")
        @Size(max = 120, message = "Variant name must not exceed 120 characters")
        String name,

        @NotNull(message = "Price is required")
        @Min(value = 0, message = "Price must be greater than or equal to 0")
        Long price,

        @Min(value = 0, message = "Initial stock quantity must be greater than or equal to 0")
        Integer stockQty
) {
}
