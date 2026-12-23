package com.petcare.order.dto;

import com.petcare.notification.event.OrderLocationEvent;
import java.time.Instant;

/**
 * STOMP WebSocket payload representing a shipper's live GPS location for an order.
 */
public record OrderLocationPayload(
        String orderCode,
        Double latitude,
        Double longitude,
        Instant updatedAt
) {
    public static OrderLocationPayload from(OrderLocationEvent event) {
        return new OrderLocationPayload(
                event.orderCode(),
                event.latitude(),
                event.longitude(),
                event.updatedAt()
        );
    }
}
