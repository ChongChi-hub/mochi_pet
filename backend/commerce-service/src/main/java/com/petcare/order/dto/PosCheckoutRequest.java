package com.petcare.order.dto;

import com.petcare.common.domain.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Counter (POS) order checkout request submitted by SALES or ADMIN staff.
 */
public record PosCheckoutRequest(
        @NotEmpty(message = "Vui lòng chọn ít nhất một sản phẩm")
        @Valid
        List<PosCheckoutItemRequest> items,

        @NotNull(message = "Vui lòng chọn phương thức thanh toán")
        PaymentMethod paymentMethod,

        @Size(max = 150, message = "Tên khách hàng tối đa 150 ký tự")
        String customerName,

        @Size(max = 30, message = "Số điện thoại tối đa 30 ký tự")
        String customerPhone,

        Long customerId,

        Long branchId,

        @Size(max = 40, message = "Mã giảm giá tối đa 40 ký tự")
        String voucherCode,

        @Size(max = 1000, message = "Ghi chú tối đa 1000 ký tự")
        String note
) {
}
