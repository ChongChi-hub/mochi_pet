package com.petcare.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for updating the authenticated user's profile fields.
 */
public record UpdateProfileRequest(
        @NotBlank(message = "Vui lòng nhập họ và tên")
        @Size(max = 150, message = "Họ và tên không được vượt quá 150 ký tự")
        String fullName,

        @Size(max = 30, message = "Số điện thoại không được vượt quá 30 ký tự")
        String phone
) {
}
