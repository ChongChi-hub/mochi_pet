package com.petcare.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Single historical message in an AI assistant conversation.
 */
public record AssistantTurnRequest(
        @NotBlank(message = "Vai trò hội thoại không được để trống.")
        String role,
        @NotBlank(message = "Nội dung hội thoại không được để trống.")
        @Size(max = 2000, message = "Nội dung lịch sử hội thoại tối đa 2000 ký tự.")
        String content
) {
}
