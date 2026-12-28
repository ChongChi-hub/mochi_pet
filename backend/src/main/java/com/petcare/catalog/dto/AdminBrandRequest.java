package com.petcare.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Admin/Sales payload for creating or updating a product brand.
 */
public record AdminBrandRequest(
        @NotBlank(message = "Tên thương hiệu không được để trống")
        @Size(max = 120, message = "Tên thương hiệu không được vượt quá 120 ký tự")
        String name,

        String logoUrl
) {
}
