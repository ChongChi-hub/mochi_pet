package com.petcare.common.domain;

/**
 * Lifecycle statuses for a payment transaction.
 */
public enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    REFUND_PENDING,
    REFUNDED
}
