package com.petcare.pet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for updating a pet profile's avatar URL.
 */
public record PetAvatarRequest(
        @NotBlank(message = "Avatar URL is required")
        @Size(max = 2048, message = "Avatar URL must not exceed 2048 characters")
        String avatarUrl
) {
}
