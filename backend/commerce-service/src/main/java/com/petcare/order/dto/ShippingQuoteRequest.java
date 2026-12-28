package com.petcare.order.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

/**
 * Request payload for quoting nearest-branch distance shipping fee prior to checkout.
 */
public record ShippingQuoteRequest(
        Long addressId,

        @DecimalMin(value = "-90.0", message = "Vĩ độ phải nằm trong khoảng -90 đến 90")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải nằm trong khoảng -90 đến 90")
        Double shippingLatitude,

        @DecimalMin(value = "-180.0", message = "Kinh độ phải nằm trong khoảng -180 đến 180")
        @DecimalMax(value = "180.0", message = "Kinh độ phải nằm trong khoảng -180 đến 180")
        Double shippingLongitude,

        @Min(value = 0, message = "Tạm tính đơn hàng không được âm")
        long subtotal
) {
}
