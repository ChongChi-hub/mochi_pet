package com.petcare.notification.event;

/**
 * Domain event published inside an active transaction when a shipper reports delivery failure
 * and active ADMIN and SALES staff should be alerted.
 */
public record DeliveryFailedAlertEvent(
        String orderCode,
        String reason
) {
}
