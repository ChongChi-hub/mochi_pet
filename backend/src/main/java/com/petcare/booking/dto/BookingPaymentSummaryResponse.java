package com.petcare.booking.dto;

import com.petcare.payment.domain.Payment;
import com.petcare.payment.domain.PaymentProvider;
import com.petcare.payment.domain.PaymentStatus;
import com.petcare.payment.domain.PaymentType;
import com.petcare.payment.dto.RefundBankInfoResponse;
import java.time.Instant;

/**
 * Compact payment ledger view embedded in booking detail responses.
 */
public record BookingPaymentSummaryResponse(
        Long id,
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
    public static BookingPaymentSummaryResponse from(Payment payment) {
        return new BookingPaymentSummaryResponse(
                payment.getId(),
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
