package com.petcare.payment.dto;

/**
 * Non-mutating VNPay return URL verification payload for frontend display only.
 */
public record VnpayReturnResponse(
        boolean verified,
        boolean success,
        String orderCode,
        String bookingCode,
        String txnRef,
        Long amount,
        String responseCode,
        String message
) {
}
