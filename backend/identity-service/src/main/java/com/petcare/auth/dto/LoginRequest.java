package com.petcare.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Email/password login payload.
 */
public record LoginRequest(
        @NotBlank(message = "Vui lòng nhập email")
        @Email(message = "Email không đúng định dạng")
        String email,

        @NotBlank(message = "Vui lòng nhập mật khẩu")
        String password
) {
    public LoginRequest {
        email = email == null ? null : email.trim();
    }
}
