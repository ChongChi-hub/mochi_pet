package com.petcare.catalog.domain;

/**
 * Ledger reason for an inventory stock movement.
 */
public enum InventoryMovementReason {
    ORDER,
    CANCEL,
    IMPORT,
    ADJUST
}
