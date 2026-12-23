package com.petcare.payment.dto;

import com.petcare.booking.domain.Booking;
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
        Long bookingId,
        String bookingCode,
        PaymentType paymentType,
        PaymentProvider provider,
        String txnRef,
        long amount,
        PaymentStatus status,
        Instant paidAt,
        Instant createdAt,
        RefundBankInfoResponse refundBankInfo,
        Instant refundedAt
) {
    public static PaymentResponse from(Payment payment) {
        Order order = payment.getOrder();
        Booking booking = payment.getBooking();
        return new PaymentResponse(
                payment.getId(),
                order != null ? order.getId() : null,
                order != null ? order.getCode() : null,
                booking != null ? booking.getId() : null,
                booking != null ? booking.getCode() : null,
                payment.getPaymentType(),
                payment.getProvider(),
                payment.getTxnRef(),
                payment.getAmount(),
                payment.getStatus(),
                payment.getPaidAt(),
                payment.getCreatedAt(),
                RefundBankInfoResponse.from(payment),
                payment.getRefundedAt()
        );
    }
}
