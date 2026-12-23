package com.petcare.booking.dto;

import com.petcare.booking.domain.ServiceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Admin request payload for creating or updating a spa, grooming, or hotel service.
 */
public record AdminServiceRequest(
        @NotBlank(message = "Tên dịch vụ không được để trống")
        @Size(max = 150, message = "Tên dịch vụ không được vượt quá 150 ký tự")
        String name,

        @NotNull(message = "Loại dịch vụ không được để trống")
        ServiceType type,

        @Size(max = 2000, message = "Mô tả dịch vụ không được vượt quá 2000 ký tự")
        String description,

        @NotNull(message = "Trạng thái hoạt động không được để trống")
        Boolean active
) {
}
