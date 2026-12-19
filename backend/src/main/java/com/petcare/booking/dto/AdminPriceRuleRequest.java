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
        @NotNull(message = "Service ID is required")
        Long serviceId,

        @NotNull(message = "Species is required")
        PriceRuleSpecies species,

        @NotNull(message = "Minimum weight is required")
        @DecimalMin(value = "0.00", message = "Minimum weight must be >= 0.00")
        @DecimalMax(value = "999.99", message = "Weight must not exceed 999.99 kg")
        @Digits(integer = 3, fraction = 2, message = "Weight must have at most 3 integer digits and 2 decimals")
        BigDecimal minWeightKg,

        @NotNull(message = "Maximum weight is required")
        @DecimalMin(value = "0.00", message = "Maximum weight must be >= 0.00")
        @DecimalMax(value = "999.99", message = "Weight must not exceed 999.99 kg")
        @Digits(integer = 3, fraction = 2, message = "Weight must have at most 3 integer digits and 2 decimals")
        BigDecimal maxWeightKg,

        @NotNull(message = "Price is required")
        @Min(value = 0, message = "Price must be >= 0")
        Long price,

        @NotNull(message = "Duration minutes is required")
        @Min(value = 1, message = "Duration minutes must be >= 1")
        Integer durationMinutes
) {
}
