package com.petcare.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload to resend a registration OTP to a pending email address.
 */
public record ResendRegistrationOtpRequest(
        @NotBlank(message = "Vui lòng nhập email")
        @Email(message = "Email không đúng định dạng")
        @Size(max = 255, message = "Email không được vượt quá 255 ký tự")
        String email
) {
    public ResendRegistrationOtpRequest {
        email = email == null ? null : email.trim();
    }
}
