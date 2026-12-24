package com.petcare.voucher.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.petcare.voucher.domain.VoucherDiscountType;
import com.petcare.voucher.domain.VoucherScope;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Request payload for creating or updating a promotional voucher.
 */
public record AdminVoucherRequest(
        @NotBlank(message = "Vui lòng nhập mã giảm giá")
        @Size(max = 40, message = "Mã giảm giá không được vượt quá 40 ký tự")
        String code,

        @NotBlank(message = "Vui lòng nhập tên phiếu giảm giá")
        @Size(max = 150, message = "Tên phiếu giảm giá không được vượt quá 150 ký tự")
        String name,

        @Size(max = 500, message = "Mô tả không được vượt quá 500 ký tự")
        String description,

        VoucherScope voucherScope,

        @NotNull(message = "Vui lòng chọn loại giảm giá")
        VoucherDiscountType discountType,

        @Min(value = 0, message = "Giá trị giảm không được âm")
        Long discountValue,

        @Min(value = 1, message = "Mức giảm tối đa phải lớn hơn 0")
        Long maxDiscountAmount,

        @Min(value = 0, message = "Giá trị đơn hàng tối thiểu không được âm")
        Long minOrderAmount,

        @NotNull(message = "Vui lòng nhập giới hạn lượt sử dụng")
        @Min(value = 1, message = "Giới hạn lượt sử dụng phải lớn hơn 0")
        Integer usageLimit,

        @NotNull(message = "Vui lòng nhập thời gian bắt đầu")
        Instant startsAt,

        @NotNull(message = "Vui lòng nhập thời gian kết thúc")
        Instant endsAt,

        @JsonProperty("isActive")
        Boolean isActive
) {
    public AdminVoucherRequest(
            String code,
            String name,
            String description,
            VoucherDiscountType discountType,
            Long discountValue,
            Long maxDiscountAmount,
            Long minOrderAmount,
            Integer usageLimit,
            Instant startsAt,
            Instant endsAt,
            Boolean isActive
    ) {
        this(
                code,
                name,
                description,
                VoucherScope.ORDER,
                discountType,
                discountValue,
                maxDiscountAmount,
                minOrderAmount,
                usageLimit,
                startsAt,
                endsAt,
                isActive
        );
    }
}
