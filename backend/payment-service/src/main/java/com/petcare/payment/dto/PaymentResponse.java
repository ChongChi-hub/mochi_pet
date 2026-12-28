package com.petcare.payment.dto;

import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.common.dto.RefundBankInfoResponse;
import com.petcare.payment.domain.Payment;
import com.petcare.payment.service.PaymentRefundSupport;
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
        return new PaymentResponse(
                payment.getId(),
                payment.getOrderId(),
                payment.getOrderCode(),
                payment.getBookingId(),
                payment.getBookingCode(),
                payment.getPaymentType(),
                payment.getProvider(),
                payment.getTxnRef(),
                payment.getAmount(),
                payment.getStatus(),
                payment.getPaidAt(),
                payment.getCreatedAt(),
                PaymentRefundSupport.toRefundBankInfo(payment),
                payment.getRefundedAt()
        );
    }
}
