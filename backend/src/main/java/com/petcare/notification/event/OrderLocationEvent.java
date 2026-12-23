package com.petcare.notification.event;

import java.time.Instant;

/**
 * Domain event emitted when a shipper updates live coordinates for a SHIPPING order.
 */
public record OrderLocationEvent(
        Long userId,
        String orderCode,
        Double latitude,
        Double longitude,
        Instant updatedAt
) {
}
