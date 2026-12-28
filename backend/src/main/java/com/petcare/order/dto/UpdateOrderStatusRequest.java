package com.petcare.order.dto;

import com.petcare.common.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for updating an order's lifecycle status by admin or sales staff.
 */
public record UpdateOrderStatusRequest(
        @NotNull(message = "Trạng thái đơn hàng không được để trống")
        OrderStatus status
) {
}
