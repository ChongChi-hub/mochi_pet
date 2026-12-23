package com.petcare.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for appending a reply message to an existing support ticket.
 */
public record SupportMessageRequest(
        @NotBlank(message = "Nội dung tin nhắn không được để trống")
        @Size(max = 5000, message = "Nội dung tin nhắn không được vượt quá 5000 ký tự")
        String content
) {
}
