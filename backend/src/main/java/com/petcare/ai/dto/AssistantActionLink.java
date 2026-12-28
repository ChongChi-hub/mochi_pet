package com.petcare.ai.dto;

/**
 * Navigable frontend action pill suggested alongside an AI response.
 */
public record AssistantActionLink(
        String label,
        String path
) {
}
