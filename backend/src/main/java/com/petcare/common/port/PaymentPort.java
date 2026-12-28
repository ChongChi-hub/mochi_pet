package com.petcare.common.port;

import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.common.dto.PosPaymentInitResult;
import com.petcare.common.dto.RefundBankInfoRequest;
import com.petcare.common.dto.RefundBankInfoResponse;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Payment boundary port exposing payment queries, refund transitions, and cash/POS settlements
 * without leaking {@code Payment} JPA entities across service boundaries.
 */
public interface PaymentPort {

    List<PaymentSnapshot> findByOrderId(Long orderId);

    Map<Long, List<PaymentSnapshot>> findByOrderIds(Collection<Long> orderIds);

    List<PaymentSnapshot> findByBookingId(Long bookingId);

    Map<Long, List<PaymentSnapshot>> findByBookingIds(Collection<Long> bookingIds);

    long sumSuccessfulAmountByBookingId(Long bookingId);

    long countByStatus(PaymentStatus status);

    void markPendingOrderPaymentsFailed(Long orderId);

    PaymentSnapshot recordOrderPayment(
            Long orderId,
            String orderCode,
            Long userId,
            PaymentType paymentType,
            PaymentProvider provider,
            String txnRef,
            long amount,
            PaymentStatus status,
            Instant paidAt
    );

    PaymentSnapshot settlePendingPosPayment(
            Long orderId,
            String orderCode,
            Long userId,
            long totalAmount,
            String fallbackTxnRef,
            Instant paidAt
    );

    boolean transitionOrderPaymentsToRefundPending(
            Long orderId,
            RefundBankInfoRequest refundBankInfo,
            Instant submittedAt
    );

    void markPendingBookingDepositsFailed(Long bookingId);

    long transitionBookingPaymentsToRefundPending(
            Long bookingId,
            RefundBankInfoRequest refundBankInfo,
            Instant submittedAt
    );

    PosPaymentInitResult createPosPayosPayment(String orderCode);

    record PaymentSnapshot(
            Long id,
            Long orderId,
            String orderCode,
            Long bookingId,
            String bookingCode,
            Long userId,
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
    }
}
