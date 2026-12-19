package com.petcare.payment.dto;

/**
 * Result of recording a booking balance payment, including a VNPay redirect URL when applicable.
 */
public record BalancePaymentResponse(
        PaymentResponse payment,
        String paymentUrl
) {
}
