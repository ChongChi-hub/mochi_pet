package com.petcare.catalog.dto;

import com.petcare.catalog.domain.ProductStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Admin/Sales payload for toggling a product's visibility status ({@code ACTIVE} or {@code HIDDEN}).
 */
public record AdminProductStatusRequest(
        @NotNull(message = "Trạng thái sản phẩm không được để trống")
        ProductStatus status
) {
}
