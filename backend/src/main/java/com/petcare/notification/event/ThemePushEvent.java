package com.petcare.notification.event;

import java.time.Instant;

/**
 * Domain event emitted when Admin changes the active site visual theme.
 */
public record ThemePushEvent(
        String activeTheme,
        Instant updatedAt
) {
}
