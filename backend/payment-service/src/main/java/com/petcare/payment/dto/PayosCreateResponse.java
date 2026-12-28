package com.petcare.payment.dto;

/**
 * PayOS payment link response containing checkout URL, VietQR data, and transaction identifiers.
 */
public record PayosCreateResponse(
        String checkoutUrl,
        String qrCode,
        String paymentLinkId,
        String txnRef,
        long payosOrderCode,
        long amount,
        String orderCode,
        String bookingCode
) {
}
