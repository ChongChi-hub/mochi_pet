package com.petcare.payment.dto;

import com.petcare.payment.domain.PaymentProvider;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload to collect the remaining 70% booking balance at the counter or via PayOS.
 */
public record BalancePaymentRequest(
        @NotNull(message = "Phương thức thanh toán không được để trống")
        PaymentProvider provider
) {
}
