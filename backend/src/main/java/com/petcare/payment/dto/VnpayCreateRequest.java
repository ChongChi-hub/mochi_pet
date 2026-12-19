package com.petcare.payment.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload to initiate a VNPay sandbox payment URL for an existing pending order.
 */
public record VnpayCreateRequest(
        @NotBlank(message = "Order code is required")
        String orderCode
) {
}
