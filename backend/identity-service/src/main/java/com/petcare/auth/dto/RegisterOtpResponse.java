package com.petcare.auth.dto;

/**
 * Response returned when a registration OTP is dispatched or resent.
 */
public record RegisterOtpResponse(
        String email,
        long expiresInSeconds,
        long resendCooldownSeconds
) {
}
