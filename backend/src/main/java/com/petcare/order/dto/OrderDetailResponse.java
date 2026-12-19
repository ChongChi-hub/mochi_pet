package com.petcare.order.dto;

import com.petcare.order.domain.Order;
import com.petcare.order.domain.OrderPaymentStatus;
import com.petcare.order.domain.OrderStatus;
import com.petcare.order.domain.PaymentMethod;
import com.petcare.payment.domain.Payment;
import java.time.Instant;
import java.util.List;

/**
 * Full order details including line items, cancellation eligibility, and latest payment summary.
 */
public record OrderDetailResponse(
        Long id,
        String code,
        OrderStatus status,
        PaymentMethod paymentMethod,
        OrderPaymentStatus paymentStatus,
        long subtotal,
        long shippingFee,
        long discount,
        long total,
        String receiverName,
        String receiverPhone,
        String shippingAddress,
        String note,
        boolean canCancel,
        Long latestPaymentId,
        String latestPaymentTxnRef,
        String latestPaymentStatus,
        List<OrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrderDetailResponse from(
            Order order,
            List<OrderItemResponse> items,
            Payment latestPayment,
            boolean canCancel
    ) {
        return new OrderDetailResponse(
                order.getId(),
                order.getCode(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getSubtotal(),
                order.getShippingFee(),
                order.getDiscount(),
                order.getTotal(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getShippingAddress(),
                order.getNote(),
                canCancel,
                latestPayment != null ? latestPayment.getId() : null,
                latestPayment != null ? latestPayment.getTxnRef() : null,
                latestPayment != null ? latestPayment.getStatus().name() : null,
                items,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
