package com.petcare.booking.dto;

import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.domain.ServiceType;
import java.time.Instant;
import java.util.List;

/**
 * Full service detail payload including ordered weight and species pricing rules.
 */
public record ServiceDetailResponse(
        Long id,
        String name,
        ServiceType type,
        String description,
        boolean active,
        List<ServicePriceRuleResponse> priceRules,
        Instant createdAt
) {
    public static ServiceDetailResponse from(ServiceItem service, List<ServicePriceRule> rules) {
        List<ServicePriceRuleResponse> ruleResponses = rules == null
                ? List.of()
                : rules.stream().map(ServicePriceRuleResponse::from).toList();
        return new ServiceDetailResponse(
                service.getId(),
                service.getName(),
                service.getType(),
                service.getDescription(),
                service.isActive(),
                ruleResponses,
                service.getCreatedAt()
        );
    }
}
