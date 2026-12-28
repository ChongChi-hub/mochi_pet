package com.petcare.booking.dto;

import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.common.dto.RefundBankInfoResponse;
import com.petcare.common.port.PaymentPort.PaymentSnapshot;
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
    public static BookingPaymentSummaryResponse from(PaymentSnapshot payment) {
        return new BookingPaymentSummaryResponse(
                payment.id(),
                payment.paymentType(),
                payment.provider(),
                payment.txnRef(),
                payment.amount(),
                payment.status(),
                payment.paidAt(),
                payment.createdAt(),
                payment.refundBankInfo(),
                payment.refundedAt()
        );
    }
}
