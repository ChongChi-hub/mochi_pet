package com.petcare.common.domain;

/**
 * Lifecycle statuses for a customer order.
 */
public enum OrderStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    PROCESSING,
    READY_FOR_SHIPPING,
    SHIPPING,
    DELIVERY_FAILED,
    COMPLETED,
    CANCELLED
}
