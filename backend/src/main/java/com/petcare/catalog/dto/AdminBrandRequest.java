package com.petcare.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Admin/Sales payload for creating or updating a product brand.
 */
public record AdminBrandRequest(
        @NotBlank(message = "Brand name is required")
        @Size(max = 120, message = "Brand name must not exceed 120 characters")
        String name,

        String logoUrl
) {
}
