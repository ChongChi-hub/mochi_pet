package com.petcare.catalog.dto;

import com.petcare.catalog.domain.InventoryMovementReason;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Admin/Sales payload for manual inventory adjustment with non-zero delta and mandatory reason note.
 */
public record InventoryAdjustRequest(
        @NotNull(message = "Mã phân loại sản phẩm không được để trống")
        Long variantId,

        @NotNull(message = "Số lượng điều chỉnh không được để trống")
        Integer delta,

        InventoryMovementReason reason,

        @NotBlank(message = "Ghi chú điều chỉnh không được để trống")
        String note
) {
}
