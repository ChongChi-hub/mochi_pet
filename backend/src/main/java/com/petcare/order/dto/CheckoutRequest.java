package com.petcare.order.dto;

import com.petcare.common.domain.NameTagType;
import com.petcare.common.domain.PaymentMethod;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating an order from the authenticated customer's shopping cart.
 */
public record CheckoutRequest(
        Long addressId,
        @Size(max = 150, message = "Tên người nhận không được vượt quá 150 ký tự")
        String receiverName,
        @Size(max = 30, message = "Số điện thoại người nhận không được vượt quá 30 ký tự")
        String receiverPhone,
        @Size(max = 500, message = "Địa chỉ giao hàng không được vượt quá 500 ký tự")
        String shippingAddress,
        @NotNull(message = "Phương thức thanh toán không được để trống")
        PaymentMethod paymentMethod,
        @Size(max = 1000, message = "Ghi chú đơn hàng không được vượt quá 1000 ký tự")
        String note,
        @DecimalMin(value = "-90.0", message = "Vĩ độ phải nằm trong khoảng -90 đến 90")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải nằm trong khoảng -90 đến 90")
        Double shippingLatitude,
        @DecimalMin(value = "-180.0", message = "Kinh độ phải nằm trong khoảng -180 đến 180")
        @DecimalMax(value = "180.0", message = "Kinh độ phải nằm trong khoảng -180 đến 180")
        Double shippingLongitude,
        @Size(max = 40, message = "Mã giảm giá không được vượt quá 40 ký tự")
        String voucherCode,
        @Size(max = 40, message = "Mã giảm phí vận chuyển không được vượt quá 40 ký tự")
        String shippingVoucherCode,
        NameTagType nameTagType,
        @Size(max = 60, message = "Tên Boss khắc thẻ không được vượt quá 60 ký tự")
        String nameTagBossName,
        @Size(max = 60, message = "Tên Sen khắc thẻ không được vượt quá 60 ký tự")
        String nameTagSenName
) {
    public CheckoutRequest(
            Long addressId,
            String receiverName,
            String receiverPhone,
            String shippingAddress,
            PaymentMethod paymentMethod,
            String note
    ) {
        this(addressId, receiverName, receiverPhone, shippingAddress, paymentMethod, note, null, null, null, null, null, null, null);
    }

    public CheckoutRequest(
            Long addressId,
            String receiverName,
            String receiverPhone,
            String shippingAddress,
            PaymentMethod paymentMethod,
            String note,
            Double shippingLatitude,
            Double shippingLongitude,
            String voucherCode
    ) {
        this(
                addressId,
                receiverName,
                receiverPhone,
                shippingAddress,
                paymentMethod,
                note,
                shippingLatitude,
                shippingLongitude,
                voucherCode,
                null,
                null,
                null,
                null
        );
    }

    public CheckoutRequest(
            Long addressId,
            String receiverName,
            String receiverPhone,
            String shippingAddress,
            PaymentMethod paymentMethod,
            String note,
            Double shippingLatitude,
            Double shippingLongitude,
            String voucherCode,
            String shippingVoucherCode
    ) {
        this(
                addressId,
                receiverName,
                receiverPhone,
                shippingAddress,
                paymentMethod,
                note,
                shippingLatitude,
                shippingLongitude,
                voucherCode,
                shippingVoucherCode,
                null,
                null,
                null
        );
    }
}
