package com.petcare.booking.dto;

import com.petcare.booking.domain.ServiceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Admin request payload for creating or updating a spa, grooming, or hotel service.
 */
public record AdminServiceRequest(
        @NotBlank(message = "Service name is required")
        @Size(max = 150, message = "Service name must not exceed 150 characters")
        String name,

        @NotNull(message = "Service type is required")
        ServiceType type,

        @Size(max = 2000, message = "Description must not exceed 2000 characters")
        String description,

        @NotNull(message = "Active flag is required")
        Boolean active
) {
}
