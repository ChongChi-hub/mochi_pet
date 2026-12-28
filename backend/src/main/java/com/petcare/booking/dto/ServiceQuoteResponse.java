package com.petcare.booking.dto;

import com.petcare.booking.domain.ServiceType;
import com.petcare.common.domain.PetSpecies;
import com.petcare.common.domain.MembershipTier;
import java.math.BigDecimal;

/**
 * Calculated VND quote breakdown (original price, membership discount, total, 30% deposit, 70% balance, and duration).
 */
public record ServiceQuoteResponse(
        Long serviceId,
        String serviceName,
        ServiceType serviceType,
        Long petId,
        String petName,
        PetSpecies petSpecies,
        BigDecimal petWeightKg,
        long originalPrice,
        long memberDiscount,
        MembershipTier memberTier,
        int memberDiscountPercent,
        long price,
        long depositAmount,
        long balanceAmount,
        int durationMinutes
) {
    public ServiceQuoteResponse(
            Long serviceId,
            String serviceName,
            ServiceType serviceType,
            Long petId,
            String petName,
            PetSpecies petSpecies,
            BigDecimal petWeightKg,
            long price,
            long depositAmount,
            long balanceAmount,
            int durationMinutes
    ) {
        this(
                serviceId,
                serviceName,
                serviceType,
                petId,
                petName,
                petSpecies,
                petWeightKg,
                price,
                0L,
                MembershipTier.BRONZE,
                0,
                price,
                depositAmount,
                balanceAmount,
                durationMinutes
        );
    }
}
