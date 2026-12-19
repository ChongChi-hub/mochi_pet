package com.petcare.order.domain;

/**
 * Aggregated payment status stored on an {@link Order}.
 */
public enum OrderPaymentStatus {
    PENDING,
    PAID,
    FAILED,
    REFUNDED
}
