package com.petcare.common.port;

import com.petcare.common.domain.OrderChannel;
import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.PaymentMethod;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Order/Commerce lifecycle port enabling payment and engagement services to lock, query, and
 * transition order states without direct repository coupling.
 */
public interface OrderLifecyclePort {

    Optional<OrderContext> lockOrderByCode(String orderCode);

    Optional<OrderContext> lockOrderById(Long orderId);

    boolean existsOrderOwnedByUser(String orderCode, Long userId);

    long countOrdersByStatuses(Collection<OrderStatus> statuses);

    long countReadyForShippingUnassigned();

    long countOrdersByStatusAndShipperId(OrderStatus status, Long shipperId);

    OrderContext completePosPayosPayment(Long orderId, Instant paidAt);

    OrderContext confirmOnlinePayosPayment(Long orderId);

    OrderContext failPayosOrderPayment(Long orderId, String failureReason);

    void markOrderPaymentRefunded(Long orderId);

    List<CustomerOrderSummary> listRecentCustomerOrders(Long userId, int limit);

    record OrderContext(
            Long id,
            String code,
            Long userId,
            OrderStatus status,
            OrderPaymentStatus paymentStatus,
            PaymentMethod paymentMethod,
            OrderChannel orderChannel,
            Long total,
            Instant deliveredAt
    ) {
    }

    record CustomerOrderSummary(
            String code,
            String status,
            long total
    ) {
    }
}
