package com.petcare.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for updating the authenticated user's avatar URL.
 */
public record UpdateAvatarRequest(
        @NotBlank(message = "Avatar URL is required")
        @Size(max = 2048, message = "Avatar URL must not exceed 2048 characters")
        String avatarUrl
) {
}
