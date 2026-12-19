package com.petcare.payment.dto;

/**
 * Signed VNPay payment redirect URL and transaction reference created for an order or booking.
 */
public record VnpayCreateResponse(
        String paymentUrl,
        String txnRef,
        long amount,
        String orderCode,
        String bookingCode
) {
}
