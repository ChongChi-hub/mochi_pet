package com.petcare.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Payload to verify a 6-digit registration OTP and complete account creation.
 */
public record VerifyRegistrationOtpRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255, message = "Email must not exceed 255 characters")
        String email,

        @NotBlank(message = "OTP is required")
        @Pattern(regexp = "^\\d{6}$", message = "OTP must be a 6-digit code")
        String otp
) {
    public VerifyRegistrationOtpRequest {
        email = email == null ? null : email.trim();
        otp = otp == null ? null : otp.trim();
    }
}
