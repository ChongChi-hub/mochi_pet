package com.petcare.payment.dto;

import java.util.Map;

/**
 * Incoming PayOS webhook payload signed with HMAC-SHA256 over the {@code data} object.
 */
public record PayosWebhookRequest(
        String code,
        String desc,
        Boolean success,
        Map<String, Object> data,
        String signature
) {
}
