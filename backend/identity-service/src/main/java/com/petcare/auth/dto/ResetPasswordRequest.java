package com.petcare.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Password reset completion payload using an opaque single-use reset token.
 */
public record ResetPasswordRequest(
        @NotBlank(message = "Mã đặt lại mật khẩu không được để trống")
        String token,

        @NotBlank(message = "Vui lòng nhập mật khẩu mới")
        @Size(min = 8, max = 100, message = "Mật khẩu mới phải từ 8 đến 100 ký tự")
        String newPassword
) {
}
