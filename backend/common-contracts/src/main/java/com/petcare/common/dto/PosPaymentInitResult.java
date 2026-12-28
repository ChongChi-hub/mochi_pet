package com.petcare.common.dto;

/**
 * Result of initializing a PayOS VietQR payment link for an in-store POS order.
 */
public record PosPaymentInitResult(
        String paymentUrl,
        String qrCode,
        String txnRef,
        boolean payosLinkAvailable
) {
}
