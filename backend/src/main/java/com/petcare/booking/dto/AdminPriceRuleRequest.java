package com.petcare.booking.dto;

import com.petcare.booking.domain.PriceRuleSpecies;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Admin request payload for creating or updating a service weight/species pricing rule.
 */
public record AdminPriceRuleRequest(
        @NotNull(message = "Mã dịch vụ không được để trống")
        Long serviceId,

        @NotNull(message = "Loài thú cưng không được để trống")
        PriceRuleSpecies species,

        @NotNull(message = "Cân nặng tối thiểu không được để trống")
        @DecimalMin(value = "0.00", message = "Cân nặng tối thiểu phải lớn hơn hoặc bằng 0.00 kg")
        @DecimalMax(value = "999.99", message = "Cân nặng không được vượt quá 999.99 kg")
        @Digits(integer = 3, fraction = 2, message = "Cân nặng chỉ được có tối đa 3 chữ số phần nguyên và 2 chữ số thập phân")
        BigDecimal minWeightKg,

        @NotNull(message = "Cân nặng tối đa không được để trống")
        @DecimalMin(value = "0.00", message = "Cân nặng tối đa phải lớn hơn hoặc bằng 0.00 kg")
        @DecimalMax(value = "999.99", message = "Cân nặng không được vượt quá 999.99 kg")
        @Digits(integer = 3, fraction = 2, message = "Cân nặng chỉ được có tối đa 3 chữ số phần nguyên và 2 chữ số thập phân")
        BigDecimal maxWeightKg,

        @NotNull(message = "Giá dịch vụ không được để trống")
        @Min(value = 0, message = "Giá dịch vụ phải lớn hơn hoặc bằng 0")
        Long price,

        @NotNull(message = "Thời lượng thực hiện không được để trống")
        @Min(value = 1, message = "Thời lượng thực hiện phải từ 1 phút trở lên")
        Integer durationMinutes
) {
}
