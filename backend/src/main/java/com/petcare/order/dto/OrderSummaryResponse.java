package com.petcare.order.dto;

import com.petcare.branch.domain.StoreBranch;
import com.petcare.order.domain.Order;
import com.petcare.common.domain.OrderChannel;
import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.PaymentMethod;
import com.petcare.common.domain.MembershipTier;
import com.petcare.common.domain.NameTagType;
import java.time.Instant;

/**
 * Paginated summary view for customer, admin, and shipper order listings.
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
        Instant createdAt,
        Long shipperId,
        String shipperName,
        String shipperPhone,
        String deliveryFailureReason,
        Instant deliveryFailedAt,
        Integer deliveryAttemptCount,
        Long branchId,
        String branchName,
        Double shippingDistanceKm,
        Double shippingLat,
        Double shippingLng,
        Double shipperLat,
        Double shipperLng,
        Instant shipperLocationUpdatedAt,
        String voucherCode,
        String shippingVoucherCode,
        long shippingDiscount,
        OrderChannel orderChannel,
        long memberDiscount,
        MembershipTier memberTier,
        String shipperCurrentRoad,
        boolean refundPending,
        NameTagType nameTagType,
        String nameTagBossName,
        String nameTagSenName,
        long nameTagFee
) {
    public OrderSummaryResponse(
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
        this(
                id,
                code,
                status,
                paymentMethod,
                paymentStatus,
                total,
                itemCount,
                receiverName,
                receiverPhone,
                createdAt,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0L,
                OrderChannel.ONLINE,
                0L,
                null,
                null,
                false,
                NameTagType.NONE,
                null,
                null,
                0L
        );
    }

    public OrderSummaryResponse(
            Long id,
            String code,
            OrderStatus status,
            PaymentMethod paymentMethod,
            OrderPaymentStatus paymentStatus,
            long total,
            int itemCount,
            String receiverName,
            String receiverPhone,
            Instant createdAt,
            Long shipperId,
            String shipperName,
            String shipperPhone
    ) {
        this(
                id,
                code,
                status,
                paymentMethod,
                paymentStatus,
                total,
                itemCount,
                receiverName,
                receiverPhone,
                createdAt,
                shipperId,
                shipperName,
                shipperPhone,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0L,
                OrderChannel.ONLINE,
                0L,
                null,
                null,
                false,
                NameTagType.NONE,
                null,
                null,
                0L
        );
    }

    public OrderSummaryResponse(
            Long id,
            String code,
            OrderStatus status,
            PaymentMethod paymentMethod,
            OrderPaymentStatus paymentStatus,
            long total,
            int itemCount,
            String receiverName,
            String receiverPhone,
            Instant createdAt,
            Long shipperId,
            String shipperName,
            String shipperPhone,
            String deliveryFailureReason,
            Instant deliveryFailedAt,
            Integer deliveryAttemptCount
    ) {
        this(
                id,
                code,
                status,
                paymentMethod,
                paymentStatus,
                total,
                itemCount,
                receiverName,
                receiverPhone,
                createdAt,
                shipperId,
                shipperName,
                shipperPhone,
                deliveryFailureReason,
                deliveryFailedAt,
                deliveryAttemptCount,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0L,
                OrderChannel.ONLINE,
                0L,
                null,
                null,
                false,
                NameTagType.NONE,
                null,
                null,
                0L
        );
    }

    public static OrderSummaryResponse from(Order order, int itemCount) {
        return from(order, itemCount, false);
    }

    public static OrderSummaryResponse from(Order order, int itemCount, boolean refundPending) {
        StoreBranch branch = order.getBranch();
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
                order.getCreatedAt(),
                order.getShipperId(),
                order.getShipperName(),
                order.getShipperPhone(),
                order.getDeliveryFailureReason(),
                order.getDeliveryFailedAt(),
                order.getDeliveryAttemptCount(),
                branch != null ? branch.getId() : null,
                branch != null ? branch.getName() : null,
                order.getShippingDistanceKm(),
                order.getShippingLat(),
                order.getShippingLng(),
                order.getShipperLat(),
                order.getShipperLng(),
                order.getShipperLocationUpdatedAt(),
                order.getVoucherCode(),
                order.getShippingVoucherCode(),
                order.getShippingDiscount(),
                order.getOrderChannel(),
                order.getMemberDiscount(),
                order.getMemberTier(),
                order.getShipperCurrentRoad(),
                refundPending,
                order.getNameTagType(),
                order.getNameTagBossName(),
                order.getNameTagSenName(),
                order.getNameTagFee()
        );
    }
}
