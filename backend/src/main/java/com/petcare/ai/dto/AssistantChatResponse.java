package com.petcare.ai.dto;

import java.util.List;

/**
 * Response returned by {@code POST /api/v1/ai/chat}.
 */
public record AssistantChatResponse(
        String reply,
        String mode,
        String model,
        List<AssistantActionLink> suggestedLinks,
        List<AssistantProductCard> suggestedProducts
) {
}
