package com.petcare.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload when a shipper reports a failed delivery attempt for a shipped order.
 */
public record ShipperDeliveryFailureRequest(
        @NotBlank(message = "Lý do giao hàng thất bại không được để trống")
        @Size(max = 500, message = "Lý do giao hàng thất bại không được vượt quá 500 ký tự")
        String reason
) {
}
