package com.petcare.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for updating the authenticated user's avatar URL.
 */
public record UpdateAvatarRequest(
        @NotBlank(message = "Vui lòng cung cấp đường dẫn ảnh đại diện")
        @Size(max = 2048, message = "Đường dẫn ảnh đại diện không được vượt quá 2048 ký tự")
        String avatarUrl
) {
}
