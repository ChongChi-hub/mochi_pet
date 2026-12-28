package com.petcare.order.service;

import com.petcare.catalog.domain.InventoryMovement;
import com.petcare.catalog.domain.InventoryMovementReason;
import com.petcare.catalog.repository.InventoryMovementRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.domain.MembershipSourceType;
import com.petcare.common.domain.OrderChannel;
import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.order.domain.Order;
import com.petcare.order.domain.OrderItem;
import com.petcare.order.repository.OrderItemRepository;
import com.petcare.voucher.service.VoucherService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared commerce compensation and membership spend helpers used by both {@link OrderService}
 * and {@link OrderLifecyclePortImpl} without introducing bean circularity.
 */
@Component
public class OrderStockAndVoucherHelper {

    private final OrderItemRepository orderItemRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final VoucherService voucherService;
    private final IdentityPort identityPort;

    public OrderStockAndVoucherHelper(
            OrderItemRepository orderItemRepository,
            ProductVariantRepository productVariantRepository,
            InventoryMovementRepository inventoryMovementRepository,
            VoucherService voucherService,
            IdentityPort identityPort
    ) {
        this.orderItemRepository = orderItemRepository;
        this.productVariantRepository = productVariantRepository;
        this.inventoryMovementRepository = inventoryMovementRepository;
        this.voucherService = voucherService;
        this.identityPort = identityPort;
    }

    @Transactional
    public void recordOrderMembershipSpend(Order order) {
        if (order == null
                || order.getStatus() != OrderStatus.COMPLETED
                || order.getPaymentStatus() != OrderPaymentStatus.PAID
                || order.getUserId() == null) {
            return;
        }
        long effectiveShippingFee = Math.max(0L, order.getShippingFee() - order.getShippingDiscount());
        long qualifiedAmount = Math.max(0L, order.getTotal() - effectiveShippingFee);
        if (qualifiedAmount <= 0L) {
            return;
        }
        MembershipSourceType sourceType = order.getOrderChannel() == OrderChannel.POS
                ? MembershipSourceType.ORDER_POS
                : MembershipSourceType.ORDER_ONLINE;
        identityPort.recordMembershipSpend(
                order.getUserId(),
                sourceType,
                order.getId(),
                order.getCode(),
                qualifiedAmount
        );
    }

    @Transactional
    public void releaseVoucherForOrder(Order order) {
        if (order == null) {
            return;
        }
        if (order.getVoucher() != null) {
            voucherService.releaseVoucherFromOrder(order.getVoucher());
        }
        if (order.getShippingVoucher() != null) {
            voucherService.releaseVoucherFromOrder(order.getShippingVoucher());
        }
    }

    @Transactional
    public void restoreStockForOrder(Order order, Long actorId, String note) {
        Long orderId = order.getId();
        List<OrderItem> orderItems = orderItemRepository.findByOrderIdOrderByIdAsc(orderId);
        if (orderItems.isEmpty()) {
            return;
        }

        List<VariantQty> variantQuantities = orderItems.stream()
                .map(item -> new VariantQty(item.getVariant().getId(), item.getQuantity()))
                .sorted(Comparator.comparing(VariantQty::variantId))
                .toList();

        for (VariantQty vq : variantQuantities) {
            productVariantRepository.incrementStock(vq.variantId(), vq.quantity());
        }

        String normalizedNote = InputValidationSupport.normalizeOptionalText(note);
        List<InventoryMovement> movements = new ArrayList<>(variantQuantities.size());
        for (VariantQty vq : variantQuantities) {
            InventoryMovement movement = new InventoryMovement();
            movement.setVariant(productVariantRepository.getReferenceById(vq.variantId()));
            movement.setDelta(vq.quantity());
            movement.setReason(InventoryMovementReason.CANCEL);
            movement.setRefId(orderId);
            movement.setNote(normalizedNote);
            movement.setCreatedByUserId(actorId);
            movements.add(movement);
        }
        inventoryMovementRepository.saveAllAndFlush(movements);
    }

    private record VariantQty(Long variantId, int quantity) {
    }
}
