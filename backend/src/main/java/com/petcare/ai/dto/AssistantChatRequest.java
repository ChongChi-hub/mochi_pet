package com.petcare.ai.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Chat prompt payload sent from the Mochi Pet AI Assistant floating widget.
 */
public record AssistantChatRequest(
        @NotBlank(message = "Vui lòng nhập câu hỏi hoặc nội dung cần tư vấn.")
        @Size(max = 1000, message = "Câu hỏi tối đa 1000 ký tự.")
        String message,
        @Size(max = 16, message = "Lịch sử hội thoại gửi kèm tối đa 16 lượt.")
        List<@Valid AssistantTurnRequest> history
) {
}
