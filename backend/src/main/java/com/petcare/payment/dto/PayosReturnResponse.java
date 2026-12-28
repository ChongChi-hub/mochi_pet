package com.petcare.payment.dto;

/**
 * PayOS return URL verification and synchronization payload for frontend display.
 */
public record PayosReturnResponse(
        boolean verified,
        boolean success,
        String status,
        String orderCode,
        String bookingCode,
        String txnRef,
        Long amount,
        String message
) {
}
