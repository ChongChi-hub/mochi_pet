package com.petcare.common.domain;

/**
 * Aggregated payment status stored on an order.
 */
public enum OrderPaymentStatus {
    PENDING,
    PAID,
    FAILED,
    REFUNDED
}
