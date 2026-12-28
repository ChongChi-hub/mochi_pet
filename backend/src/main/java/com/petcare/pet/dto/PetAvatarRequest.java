package com.petcare.pet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for updating a pet profile's avatar URL.
 */
public record PetAvatarRequest(
        @NotBlank(message = "URL ảnh đại diện không được để trống")
        @Size(max = 2048, message = "URL ảnh đại diện không được vượt quá 2048 ký tự")
        String avatarUrl
) {
}
