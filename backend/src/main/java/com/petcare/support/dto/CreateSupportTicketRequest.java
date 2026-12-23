package com.petcare.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating a customer support ticket and its initial message.
 */
public record CreateSupportTicketRequest(
        @NotBlank(message = "Tiêu đề không được để trống")
        @Size(max = 200, message = "Tiêu đề không được vượt quá 200 ký tự")
        String subject,

        @NotBlank(message = "Nội dung tin nhắn không được để trống")
        @Size(max = 5000, message = "Nội dung tin nhắn không được vượt quá 5000 ký tự")
        String message
) {
}
