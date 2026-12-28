package com.petcare.payment.dto;

/**
 * Result of recording a booking balance payment, including PayOS checkout URL and VietQR payload when applicable.
 */
public record BalancePaymentResponse(
        PaymentResponse payment,
        String paymentUrl,
        String qrCode
) {
    public BalancePaymentResponse(PaymentResponse payment, String paymentUrl) {
        this(payment, paymentUrl, null);
    }
}
