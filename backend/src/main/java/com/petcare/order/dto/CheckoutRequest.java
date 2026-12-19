package com.petcare.order.dto;

import com.petcare.order.domain.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating an order from the authenticated customer's shopping cart.
 */
public record CheckoutRequest(
        Long addressId,
        @Size(max = 150, message = "Receiver name must not exceed 150 characters")
        String receiverName,
        @Size(max = 30, message = "Receiver phone must not exceed 30 characters")
        String receiverPhone,
        @Size(max = 500, message = "Shipping address must not exceed 500 characters")
        String shippingAddress,
        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,
        @Size(max = 1000, message = "Order note must not exceed 1000 characters")
        String note
) {
}
