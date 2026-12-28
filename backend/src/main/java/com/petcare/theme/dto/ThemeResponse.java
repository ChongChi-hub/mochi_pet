package com.petcare.theme.dto;

import java.time.Instant;

/**
 * Public/Admin representation of the active site visual theme.
 */
public record ThemeResponse(
        String activeTheme,
        Instant updatedAt
) {
}
