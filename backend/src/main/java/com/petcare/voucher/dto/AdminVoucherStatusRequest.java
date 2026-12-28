package com.petcare.voucher.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for toggling a voucher's active status.
 */
public record AdminVoucherStatusRequest(
        @NotNull(message = "Vui lòng chọn trạng thái hoạt động")
        @JsonProperty("isActive")
        Boolean isActive
) {
}
