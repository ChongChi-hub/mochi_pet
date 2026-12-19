package com.petcare.booking.dto;

import com.petcare.booking.domain.ServiceType;
import com.petcare.pet.domain.PetSpecies;
import java.math.BigDecimal;

/**
 * Calculated VND quote breakdown (total, 30% deposit, 70% balance, and duration) for a customer's pet.
 */
public record ServiceQuoteResponse(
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
}
