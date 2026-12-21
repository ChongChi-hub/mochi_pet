package com.petcare.payment.dto;

/**
 * PayOS v2 payment link details returned by {@code GET /v2/payment-requests/{orderCode}}.
 */
public record PayosPaymentInfo(
        long orderCode,
        String id,
        long amount,
        long amountPaid,
        long amountRemaining,
        String status
) {
}
