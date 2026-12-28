package com.petcare.common.event;

import com.petcare.common.domain.PaymentType;
import java.time.Instant;

/**
 * Saga integration event recorded in outbox when a payment transaction succeeds.
 */
public record PaymentSucceededEvent(
        String eventId,
        Long paymentId,
        PaymentType paymentType,
        Long orderId,
        String orderCode,
        Long bookingId,
        String bookingCode,
        Long userId,
        long amount,
        String txnRef,
        Instant paidAt
) {
}
