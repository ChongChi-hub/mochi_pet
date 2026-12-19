package com.petcare.payment.domain;

/**
 * Lifecycle statuses for a {@link Payment} transaction.
 */
public enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    REFUND_PENDING,
    REFUNDED
}
