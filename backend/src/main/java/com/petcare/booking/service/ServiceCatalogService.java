package com.petcare.booking.service;

import com.petcare.booking.domain.PriceRuleSpecies;
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.dto.ServiceDetailResponse;
import com.petcare.booking.dto.ServiceQuoteResponse;
import com.petcare.booking.dto.ServiceSummaryResponse;
import com.petcare.booking.repository.ServiceItemRepository;
import com.petcare.booking.repository.ServicePriceRuleRepository;
import com.petcare.common.domain.MembershipTier;
import com.petcare.common.domain.PetSpecies;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.PetSnapshot;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import com.petcare.common.security.AuthPrincipal;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public service catalog queries and customer pet pricing/quote engine.
 */
@Service
public class ServiceCatalogService {

    private static final double DEPOSIT_RATE = 0.30d;

    private final ServiceItemRepository serviceItemRepository;
    private final ServicePriceRuleRepository servicePriceRuleRepository;
    private final IdentityPort identityPort;

    @Autowired
    public ServiceCatalogService(
            ServiceItemRepository serviceItemRepository,
            ServicePriceRuleRepository servicePriceRuleRepository,
            IdentityPort identityPort
    ) {
        this.serviceItemRepository = serviceItemRepository;
        this.servicePriceRuleRepository = servicePriceRuleRepository;
        this.identityPort = identityPort;
    }

    /**
     * Lists active services optionally filtered by {@link ServiceType}, batch-loading price rules to avoid N+1 queries.
     */
    @Transactional(readOnly = true)
    public List<ServiceSummaryResponse> listPublicServices(ServiceType type) {
        List<ServiceItem> services = serviceItemRepository.findByIsActiveTrueOrderByIdAsc().stream()
                .filter(service -> type == null || service.getType() == type)
                .toList();
        if (services.isEmpty()) {
            return List.of();
        }

        List<Long> serviceIds = services.stream().map(ServiceItem::getId).toList();
        Map<Long, List<ServicePriceRule>> rulesByServiceId = servicePriceRuleRepository
                .findByServiceIdInOrderByIdAsc(serviceIds)
                .stream()
                .collect(Collectors.groupingBy(rule -> rule.getService().getId()));

        return services.stream()
                .map(service -> ServiceSummaryResponse.from(
                        service,
                        rulesByServiceId.getOrDefault(service.getId(), List.of())
                ))
                .toList();
    }

    /**
     * Returns full details and ordered pricing tiers for a single active service.
     */
    @Transactional(readOnly = true)
    public ServiceDetailResponse getPublicService(Long id) {
        ServiceItem service = requireActiveService(id);
        List<ServicePriceRule> rules = servicePriceRuleRepository
                .findByServiceIdOrderBySpeciesAscMinWeightKgAsc(service.getId());
        return ServiceDetailResponse.from(service, rules);
    }

    /**
     * Calculates a pet-specific VND quote including the 30% deposit and 70% balance amounts.
     */
    @Transactional(readOnly = true)
    public ServiceQuoteResponse quoteForCustomerPet(Long serviceId, Long petId, AuthPrincipal principal) {
        Long userId = principal != null ? principal.userId() : null;
        PetSnapshot pet = identityPort.requireOwnedActivePet(petId, userId);
        ServiceItem service = requireActiveService(serviceId);
        ServicePriceRule matchedRule = resolveMatchingRule(service, pet);

        long originalPrice = matchedRule.getPrice();
        MembershipTier tier = MembershipTier.BRONZE;
        if (userId != null) {
            UserSnapshot customer = identityPort.findUserById(userId).orElse(null);
            if (customer != null) {
                tier = customer.membershipTier();
            }
        }
        long memberDiscount = MembershipTier.computeDiscountAmount(tier, originalPrice);
        long finalPrice = Math.max(0L, originalPrice - memberDiscount);
        long depositAmount = Math.round(finalPrice * DEPOSIT_RATE);
        long balanceAmount = finalPrice - depositAmount;

        return new ServiceQuoteResponse(
                service.getId(),
                service.getName(),
                service.getType(),
                pet.id(),
                pet.name(),
                pet.species(),
                pet.weightKg(),
                originalPrice,
                memberDiscount,
                tier,
                tier.getDiscountPercent(),
                finalPrice,
                depositAmount,
                balanceAmount,
                matchedRule.getDurationMinutes()
        );
    }

    /**
     * Resolves an active service by id or throws 404 NOT_FOUND.
     */
    @Transactional(readOnly = true)
    public ServiceItem requireActiveService(Long serviceId) {
        ServiceItem service = serviceItemRepository.findById(serviceId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy dịch vụ"));
        if (!service.isActive()) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy dịch vụ");
        }
        return service;
    }

    /**
     * Resolves the matching pricing rule for a pet's species (exact DOG/CAT before ALL fallback) and weight.
     */
    @Transactional(readOnly = true)
    public ServicePriceRule resolveMatchingRule(ServiceItem service, PetSnapshot pet) {
        BigDecimal weight = pet.weightKg();
        if (weight == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vui lòng cập nhật cân nặng của thú cưng để tính giá dịch vụ");
        }

        List<ServicePriceRule> weightMatchedRules = servicePriceRuleRepository
                .findByServiceIdOrderBySpeciesAscMinWeightKgAsc(service.getId())
                .stream()
                .filter(rule -> rule.getMinWeightKg().compareTo(weight) <= 0
                        && rule.getMaxWeightKg().compareTo(weight) >= 0)
                .toList();

        PriceRuleSpecies preferredSpecies = toPreferredSpecies(pet.species());
        if (preferredSpecies != null) {
            for (ServicePriceRule rule : weightMatchedRules) {
                if (rule.getSpecies() == preferredSpecies) {
                    return rule;
                }
            }
        }

        for (ServicePriceRule rule : weightMatchedRules) {
            if (rule.getSpecies() == PriceRuleSpecies.ALL) {
                return rule;
            }
        }

        throw new AppException(ErrorCode.VALIDATION_ERROR, "Không có bảng giá phù hợp với loài và cân nặng của thú cưng");
    }

    private PriceRuleSpecies toPreferredSpecies(PetSpecies species) {
        if (species == PetSpecies.DOG) {
            return PriceRuleSpecies.DOG;
        }
        if (species == PetSpecies.CAT) {
            return PriceRuleSpecies.CAT;
        }
        return null;
    }
}
