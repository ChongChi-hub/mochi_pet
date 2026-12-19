package com.petcare.pet.dto;

import com.petcare.pet.domain.VaccinationSource;
import com.petcare.pet.domain.VaccinationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Payload for creating or updating a pet vaccination or deworming record.
 */
public record VaccinationRequest(
        @NotBlank(message = "Vaccine name is required")
        @Size(max = 150, message = "Vaccine name must not exceed 150 characters")
        String vaccineName,

        @NotNull(message = "Vaccination type is required")
        VaccinationType type,

        @NotNull(message = "Vaccinated date is required")
        LocalDate vaccinatedAt,

        LocalDate nextDueAt,

        String imageUrl,

        VaccinationSource source,

        String note
) {
}
