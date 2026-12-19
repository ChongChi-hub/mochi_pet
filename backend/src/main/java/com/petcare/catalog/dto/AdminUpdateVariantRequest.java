package com.petcare.catalog.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Admin/Sales payload for updating variant metadata and price without bypassing inventory movements.
 */
public record AdminUpdateVariantRequest(
        @NotBlank(message = "SKU is required")
        @Size(max = 80, message = "SKU must not exceed 80 characters")
        String sku,

        @NotBlank(message = "Variant name is required")
        @Size(max = 120, message = "Variant name must not exceed 120 characters")
        String name,

        @NotNull(message = "Price is required")
        @Min(value = 0, message = "Price must be greater than or equal to 0")
        Long price
) {
}
