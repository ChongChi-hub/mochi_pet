package com.petcare.payment.service;

import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.common.dto.PosPaymentInitResult;
import com.petcare.common.dto.RefundBankInfoRequest;
import com.petcare.common.port.PaymentPort;
import com.petcare.payment.domain.Payment;
import com.petcare.payment.repository.PaymentRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Local in-process implementation of {@link PaymentPort} owned by the payment bounded context.
 */
@Service
public class PaymentPortImpl implements PaymentPort {

    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    public PaymentPortImpl(PaymentRepository paymentRepository, PaymentService paymentService) {
        this.paymentRepository = paymentRepository;
        this.paymentService = paymentService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentSnapshot> findByOrderId(Long orderId) {
        if (orderId == null) {
            return List.of();
        }
        return paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(PaymentPortImpl::toSnapshot)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, List<PaymentSnapshot>> findByOrderIds(Collection<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<PaymentSnapshot>> map = new HashMap<>();
        for (Payment payment : paymentRepository.findByOrderIdInOrderByCreatedAtDesc(orderIds)) {
            if (payment.getOrderId() == null) {
                continue;
            }
            map.computeIfAbsent(payment.getOrderId(), ignored -> new ArrayList<>())
                    .add(toSnapshot(payment));
        }
        return map;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentSnapshot> findByBookingId(Long bookingId) {
        if (bookingId == null) {
            return List.of();
        }
        return paymentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId).stream()
                .map(PaymentPortImpl::toSnapshot)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, List<PaymentSnapshot>> findByBookingIds(Collection<Long> bookingIds) {
        if (bookingIds == null || bookingIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<PaymentSnapshot>> map = new HashMap<>();
        for (Payment payment : paymentRepository.findByBookingIdInOrderByCreatedAtDesc(bookingIds)) {
            if (payment.getBookingId() == null) {
                continue;
            }
            map.computeIfAbsent(payment.getBookingId(), ignored -> new ArrayList<>())
                    .add(toSnapshot(payment));
        }
        return map;
    }

    @Override
    @Transactional(readOnly = true)
    public long sumSuccessfulAmountByBookingId(Long bookingId) {
        if (bookingId == null) {
            return 0L;
        }
        return paymentRepository.sumSuccessfulAmountByBookingId(bookingId);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByStatus(PaymentStatus status) {
        return paymentRepository.countByStatus(status);
    }

    @Override
    @Transactional
    public void markPendingOrderPaymentsFailed(Long orderId) {
        List<Payment> payments = paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
        List<Payment> toUpdate = new ArrayList<>();
        for (Payment payment : payments) {
            if (payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.FAILED);
                toUpdate.add(payment);
            }
        }
        if (!toUpdate.isEmpty()) {
            paymentRepository.saveAllAndFlush(toUpdate);
        }
    }

    @Override
    @Transactional
    public PaymentSnapshot recordOrderPayment(
            Long orderId,
            String orderCode,
            Long userId,
            PaymentType paymentType,
            PaymentProvider provider,
            String txnRef,
            long amount,
            PaymentStatus status,
            Instant paidAt
    ) {
        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setOrderCode(orderCode);
        payment.setUserId(userId);
        payment.setPaymentType(paymentType);
        payment.setProvider(provider);
        payment.setTxnRef(txnRef);
        payment.setAmount(amount);
        payment.setStatus(status);
        payment.setPaidAt(paidAt);
        return toSnapshot(paymentRepository.saveAndFlush(payment));
    }

    @Override
    @Transactional
    public PaymentSnapshot settlePendingPosPayment(
            Long orderId,
            String orderCode,
            Long userId,
            long totalAmount,
            String fallbackTxnRef,
            Instant paidAt
    ) {
        List<Payment> existingPayments = paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
        Payment pendingPayment = existingPayments.stream()
                .filter(p -> p.getStatus() == PaymentStatus.PENDING)
                .findFirst()
                .orElse(null);

        if (pendingPayment != null) {
            pendingPayment.setStatus(PaymentStatus.SUCCESS);
            pendingPayment.setPaidAt(paidAt);
            return toSnapshot(paymentRepository.saveAndFlush(pendingPayment));
        }

        if (totalAmount > 0) {
            return recordOrderPayment(
                    orderId,
                    orderCode,
                    userId,
                    PaymentType.ORDER_FULL,
                    PaymentProvider.PAYOS,
                    fallbackTxnRef,
                    totalAmount,
                    PaymentStatus.SUCCESS,
                    paidAt
            );
        }
        return null;
    }

    @Override
    @Transactional
    public boolean transitionOrderPaymentsToRefundPending(
            Long orderId,
            RefundBankInfoRequest refundBankInfo,
            Instant submittedAt
    ) {
        List<Payment> payments = paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
        List<Payment> toUpdate = new ArrayList<>();
        for (Payment payment : payments) {
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                payment.setStatus(PaymentStatus.REFUND_PENDING);
                PaymentRefundSupport.applyRefundBankInfo(payment, refundBankInfo, submittedAt);
                toUpdate.add(payment);
            }
        }
        if (toUpdate.isEmpty()) {
            return false;
        }
        paymentRepository.saveAllAndFlush(toUpdate);
        return true;
    }

    @Override
    @Transactional
    public void markPendingBookingDepositsFailed(Long bookingId) {
        List<Payment> payments = paymentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
        List<Payment> modified = new ArrayList<>();
        for (Payment payment : payments) {
            if (payment.getPaymentType() == PaymentType.BOOKING_DEPOSIT
                    && payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.FAILED);
                modified.add(payment);
            }
        }
        if (!modified.isEmpty()) {
            paymentRepository.saveAllAndFlush(modified);
        }
    }

    @Override
    @Transactional
    public long transitionBookingPaymentsToRefundPending(
            Long bookingId,
            RefundBankInfoRequest refundBankInfo,
            Instant submittedAt
    ) {
        List<Payment> payments = paymentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
        List<Payment> modified = new ArrayList<>();
        long totalRefundAmount = 0L;
        for (Payment payment : payments) {
            if ((payment.getPaymentType() == PaymentType.BOOKING_DEPOSIT
                    || payment.getPaymentType() == PaymentType.BOOKING_BALANCE)
                    && payment.getStatus() == PaymentStatus.SUCCESS) {
                payment.setStatus(PaymentStatus.REFUND_PENDING);
                PaymentRefundSupport.applyRefundBankInfo(payment, refundBankInfo, submittedAt);
                modified.add(payment);
                totalRefundAmount += payment.getAmount();
            }
        }
        if (!modified.isEmpty()) {
            paymentRepository.saveAllAndFlush(modified);
        }
        return totalRefundAmount;
    }

    @Override
    @Transactional
    public PosPaymentInitResult createPosPayosPayment(String orderCode) {
        return paymentService.createPosPayosPayment(orderCode);
    }

    private static PaymentSnapshot toSnapshot(Payment payment) {
        return new PaymentSnapshot(
                payment.getId(),
                payment.getOrderId(),
                payment.getOrderCode(),
                payment.getBookingId(),
                payment.getBookingCode(),
                payment.getUserId(),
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
