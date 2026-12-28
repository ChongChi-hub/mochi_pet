package com.petcare.order.service;

import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.port.OrderLifecyclePort;
import com.petcare.order.domain.Order;
import com.petcare.order.repository.OrderRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Local in-process implementation of {@link OrderLifecyclePort} owned by the commerce bounded context.
 */
@Service
public class OrderLifecyclePortImpl implements OrderLifecyclePort {

    private final OrderRepository orderRepository;
    private final OrderStockAndVoucherHelper stockAndVoucherHelper;

    public OrderLifecyclePortImpl(
            OrderRepository orderRepository,
            OrderStockAndVoucherHelper stockAndVoucherHelper
    ) {
        this.orderRepository = orderRepository;
        this.stockAndVoucherHelper = stockAndVoucherHelper;
    }

    @Override
    @Transactional
    public Optional<OrderContext> lockOrderByCode(String orderCode) {
        return orderRepository.findByCodeForUpdate(orderCode).map(OrderLifecyclePortImpl::toContext);
    }

    @Override
    @Transactional
    public Optional<OrderContext> lockOrderById(Long orderId) {
        return orderRepository.findByIdForUpdate(orderId).map(OrderLifecyclePortImpl::toContext);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsOrderOwnedByUser(String orderCode, Long userId) {
        return orderCode != null && userId != null && orderRepository.existsByCodeAndUserId(orderCode, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public long countOrdersByStatuses(Collection<OrderStatus> statuses) {
        return orderRepository.countByStatusIn(statuses);
    }

    @Override
    @Transactional(readOnly = true)
    public long countReadyForShippingUnassigned() {
        return orderRepository.countByStatusAndShipperIdIsNull(OrderStatus.READY_FOR_SHIPPING);
    }

    @Override
    @Transactional(readOnly = true)
    public long countOrdersByStatusAndShipperId(OrderStatus status, Long shipperId) {
        return orderRepository.countByStatusAndShipperId(status, shipperId);
    }

    @Override
    @Transactional
    public OrderContext completePosPayosPayment(Long orderId, Instant paidAt) {
        Order order = orderRepository.findByIdForUpdate(orderId).orElseThrow();
        order.setStatus(OrderStatus.COMPLETED);
        if (order.getDeliveredAt() == null) {
            order.setDeliveredAt(paidAt);
        }
        order.setPaymentStatus(OrderPaymentStatus.PAID);
        Order saved = orderRepository.saveAndFlush(order);
        stockAndVoucherHelper.recordOrderMembershipSpend(saved);
        return toContext(saved);
    }

    @Override
    @Transactional
    public OrderContext confirmOnlinePayosPayment(Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId).orElseThrow();
        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaymentStatus(OrderPaymentStatus.PAID);
        Order saved = orderRepository.saveAndFlush(order);
        return toContext(saved);
    }

    @Override
    @Transactional
    public OrderContext failPayosOrderPayment(Long orderId, String failureReason) {
        Order order = orderRepository.findByIdForUpdate(orderId).orElseThrow();
        order.setStatus(OrderStatus.CANCELLED);
        order.setPaymentStatus(OrderPaymentStatus.FAILED);
        Order saved = orderRepository.saveAndFlush(order);
        stockAndVoucherHelper.releaseVoucherForOrder(saved);
        stockAndVoucherHelper.restoreStockForOrder(saved, saved.getUserId(), failureReason);
        return toContext(saved);
    }

    @Override
    @Transactional
    public void markOrderPaymentRefunded(Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId).orElseThrow();
        order.setPaymentStatus(OrderPaymentStatus.REFUNDED);
        orderRepository.saveAndFlush(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerOrderSummary> listRecentCustomerOrders(Long userId, int limit) {
        if (userId == null) {
            return List.of();
        }
        return orderRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(0, limit))
                .getContent()
                .stream()
                .map(o -> new CustomerOrderSummary(o.getCode(), o.getStatus().name(), o.getTotal()))
                .toList();
    }

    private static OrderContext toContext(Order order) {
        return new OrderContext(
                order.getId(),
                order.getCode(),
                order.getUserId(),
                order.getStatus(),
                order.getPaymentStatus(),
                order.getPaymentMethod(),
                order.getOrderChannel(),
                order.getTotal(),
                order.getDeliveredAt()
        );
    }
}
