package com.petcare.booking.dto;

import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.domain.ServiceType;
import java.util.List;

/**
 * Summary card representation of a bookable service with aggregated price and duration bounds.
 */
public record ServiceSummaryResponse(
        Long id,
        String name,
        ServiceType type,
        String description,
        boolean active,
        Long minPrice,
        Long maxPrice,
        Integer minDurationMinutes,
        int priceRulesCount
) {
    public static ServiceSummaryResponse from(ServiceItem service, List<ServicePriceRule> rules) {
        Long minPrice = null;
        Long maxPrice = null;
        Integer minDurationMinutes = null;
        if (rules != null && !rules.isEmpty()) {
            minPrice = rules.stream().mapToLong(ServicePriceRule::getPrice).min().orElse(0L);
            maxPrice = rules.stream().mapToLong(ServicePriceRule::getPrice).max().orElse(0L);
            minDurationMinutes = rules.stream().mapToInt(ServicePriceRule::getDurationMinutes).min().orElse(0);
        }
        int count = rules == null ? 0 : rules.size();
        return new ServiceSummaryResponse(
                service.getId(),
                service.getName(),
                service.getType(),
                service.getDescription(),
                service.isActive(),
                minPrice,
                maxPrice,
                minDurationMinutes,
                count
        );
    }
}
