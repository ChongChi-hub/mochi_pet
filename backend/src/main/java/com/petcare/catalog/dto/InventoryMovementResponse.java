package com.petcare.catalog.dto;

import com.petcare.catalog.domain.InventoryMovement;
import com.petcare.catalog.domain.InventoryMovementReason;
import java.time.Instant;

/**
 * Immutable stock movement audit entry returned for a SKU variant.
 */
public record InventoryMovementResponse(
        Long id,
        Long variantId,
        Integer delta,
        InventoryMovementReason reason,
        Long refId,
        String note,
        Long createdBy,
        Instant createdAt
) {
    public static InventoryMovementResponse from(InventoryMovement movement) {
        return new InventoryMovementResponse(
                movement.getId(),
                movement.getVariant().getId(),
                movement.getDelta(),
                movement.getReason(),
                movement.getRefId(),
                movement.getNote(),
                movement.getCreatedBy() != null ? movement.getCreatedBy().getId() : null,
                movement.getCreatedAt()
        );
    }
}
