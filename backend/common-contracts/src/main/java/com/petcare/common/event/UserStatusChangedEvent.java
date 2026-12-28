package com.petcare.common.event;

import com.petcare.common.domain.UserStatus;
import java.time.Instant;

/**
 * Integration event emitted when a user account status changes (e.g., ACTIVE <-> LOCKED).
 */
public record UserStatusChangedEvent(
        String eventId,
        Long userId,
        UserStatus status,
        Instant changedAt
) {
}
