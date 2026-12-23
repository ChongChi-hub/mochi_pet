package com.petcare.order.domain;

/**
 * Lifecycle statuses for a customer {@link Order}.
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
