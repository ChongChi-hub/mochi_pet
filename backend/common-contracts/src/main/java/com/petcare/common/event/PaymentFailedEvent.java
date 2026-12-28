package com.petcare.common.event;

import com.petcare.common.domain.PaymentType;
import java.time.Instant;

/**
 * Saga integration event recorded in outbox when a payment transaction fails or expires.
 */
public record PaymentFailedEvent(
        String eventId,
        Long paymentId,
        PaymentType paymentType,
        Long orderId,
        String orderCode,
        Long bookingId,
        String bookingCode,
        Long userId,
        String txnRef,
        Instant failedAt
) {
}
