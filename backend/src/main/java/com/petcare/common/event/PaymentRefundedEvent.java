package com.petcare.common.event;

import com.petcare.common.domain.PaymentType;
import java.time.Instant;

/**
 * Saga integration event recorded in outbox when an admin completes a manual refund.
 */
public record PaymentRefundedEvent(
        String eventId,
        Long paymentId,
        PaymentType paymentType,
        Long orderId,
        String orderCode,
        Long bookingId,
        String bookingCode,
        Long userId,
        long amount,
        Instant refundedAt
) {
}
