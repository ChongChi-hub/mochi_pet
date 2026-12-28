package com.petcare.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Logout payload identifying the refresh token to revoke.
 */
public record LogoutRequest(
        @NotBlank(message = "Refresh token không được để trống")
        String refreshToken
) {
}
