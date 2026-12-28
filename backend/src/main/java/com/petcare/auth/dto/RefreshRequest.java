package com.petcare.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Refresh token rotation request payload.
 */
public record RefreshRequest(
        @NotBlank(message = "Refresh token không được để trống")
        String refreshToken
) {
}
