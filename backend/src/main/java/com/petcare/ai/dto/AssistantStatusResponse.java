package com.petcare.ai.dto;

/**
 * Availability metadata indicating whether live Gemini API calls are configured.
 */
public record AssistantStatusResponse(
        boolean geminiConfigured,
        String model
) {
}
