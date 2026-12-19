package com.petcare.order.dto;

import com.petcare.order.domain.Order;
import com.petcare.order.domain.OrderPaymentStatus;
import com.petcare.order.domain.OrderStatus;
import com.petcare.order.domain.PaymentMethod;
import java.time.Instant;

/**
 * Paginated summary view for customer and admin order listings.
 */
public record OrderSummaryResponse(
        Long id,
        String code,
        OrderStatus status,
        PaymentMethod paymentMethod,
        OrderPaymentStatus paymentStatus,
        long total,
        int itemCount,
        String receiverName,
        String receiverPhone,
        Instant createdAt
) {
    public static OrderSummaryResponse from(Order order, int itemCount) {
        return new OrderSummaryResponse(
                order.getId(),
                order.getCode(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getTotal(),
                itemCount,
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getCreatedAt()
        );
    }
}
