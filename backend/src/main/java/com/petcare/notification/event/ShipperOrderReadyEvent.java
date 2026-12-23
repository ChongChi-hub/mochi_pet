package com.petcare.notification.event;

/**
 * Domain event published inside an active transaction when an order becomes ready for shipping
 * and all active shippers should be notified.
 */
public record ShipperOrderReadyEvent(
        String orderCode,
        String title,
        String content,
        String link
) {
}
