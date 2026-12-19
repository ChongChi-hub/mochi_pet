package com.petcare.catalog.dto;

import com.petcare.catalog.domain.InventoryMovementReason;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Admin/Sales payload for manual inventory adjustment with non-zero delta and mandatory reason note.
 */
public record InventoryAdjustRequest(
        @NotNull(message = "Variant ID is required")
        Long variantId,

        @NotNull(message = "Delta is required")
        Integer delta,

        InventoryMovementReason reason,

        @NotBlank(message = "Note is required")
        String note
) {
}
