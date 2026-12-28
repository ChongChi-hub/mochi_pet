package com.petcare.payment.dto;

/**
 * PayOS v2 payment link creation result returned by {@code POST /v2/payment-requests}.
 */
public record PayosPaymentLinkResult(
        long orderCode,
        String paymentLinkId,
        String checkoutUrl,
        String qrCode,
        String status
) {
}
