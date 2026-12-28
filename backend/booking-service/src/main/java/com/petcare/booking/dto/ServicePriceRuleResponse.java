package com.petcare.booking.dto;

import com.petcare.booking.domain.PriceRuleSpecies;
import com.petcare.booking.domain.ServicePriceRule;
import java.math.BigDecimal;

/**
 * Tiered pricing and duration rule payload for a spa, grooming, or hotel service.
 */
public record ServicePriceRuleResponse(
        Long id,
        Long serviceId,
        PriceRuleSpecies species,
        BigDecimal minWeightKg,
        BigDecimal maxWeightKg,
        long price,
        int durationMinutes
) {
    public static ServicePriceRuleResponse from(ServicePriceRule rule) {
        return new ServicePriceRuleResponse(
                rule.getId(),
                rule.getService().getId(),
                rule.getSpecies(),
                rule.getMinWeightKg(),
                rule.getMaxWeightKg(),
                rule.getPrice(),
                rule.getDurationMinutes()
        );
    }
}
