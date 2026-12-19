package com.petcare.payment.dto;

import com.petcare.order.domain.Order;
import com.petcare.payment.domain.Payment;
import com.petcare.payment.domain.PaymentProvider;
import com.petcare.payment.domain.PaymentStatus;
import com.petcare.payment.domain.PaymentType;
import java.time.Instant;

/**
 * Payment ledger view exposed to the owning customer and staff.
 */
public record PaymentResponse(
        Long id,
        Long orderId,
        String orderCode,
        PaymentType paymentType,
        PaymentProvider provider,
        String txnRef,
        long amount,
        PaymentStatus status,
        Instant paidAt,
        Instant createdAt
) {
    public static PaymentResponse from(Payment payment) {
        Order order = payment.getOrder();
        return new PaymentResponse(
                payment.getId(),
                order != null ? order.getId() : null,
                order != null ? order.getCode() : null,
                payment.getPaymentType(),
                payment.getProvider(),
                payment.getTxnRef(),
                payment.getAmount(),
                payment.getStatus(),
                payment.getPaidAt(),
                payment.getCreatedAt()
        );
    }
}
