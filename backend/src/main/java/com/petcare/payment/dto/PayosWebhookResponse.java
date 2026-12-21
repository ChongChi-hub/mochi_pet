package com.petcare.payment.dto;

/**
 * Response returned directly to PayOS webhook deliveries.
 */
public record PayosWebhookResponse(
        boolean success,
        String message
) {
}
