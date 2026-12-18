package com.petcare.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for creating or updating a customer's address book entry.
 */
public record AddressRequest(
        @NotBlank(message = "Receiver name is required")
        @Size(max = 150, message = "Receiver name must not exceed 150 characters")
        String receiverName,

        @NotBlank(message = "Phone is required")
        @Size(max = 30, message = "Phone must not exceed 30 characters")
        String phone,

        @NotBlank(message = "Province is required")
        @Size(max = 100, message = "Province must not exceed 100 characters")
        String province,

        @NotBlank(message = "District is required")
        @Size(max = 100, message = "District must not exceed 100 characters")
        String district,

        @NotBlank(message = "Ward is required")
        @Size(max = 100, message = "Ward must not exceed 100 characters")
        String ward,

        @NotBlank(message = "Street is required")
        @Size(max = 255, message = "Street must not exceed 255 characters")
        String street,

        @JsonProperty("isDefault")
        Boolean isDefault
) {
}
