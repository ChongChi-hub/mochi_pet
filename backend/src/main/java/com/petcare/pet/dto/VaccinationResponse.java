package com.petcare.pet.dto;

import com.petcare.pet.domain.PetVaccination;
import com.petcare.pet.domain.VaccinationSource;
import com.petcare.pet.domain.VaccinationType;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Public representation of a pet vaccination or deworming record.
 */
public record VaccinationResponse(
        Long id,
        Long petId,
        String vaccineName,
        VaccinationType type,
        LocalDate vaccinatedAt,
        LocalDate nextDueAt,
        String imageUrl,
        VaccinationSource source,
        String note,
        Instant createdAt
) {
    public static VaccinationResponse from(PetVaccination vaccination) {
        return new VaccinationResponse(
                vaccination.getId(),
                vaccination.getPet().getId(),
                vaccination.getVaccineName(),
                vaccination.getType(),
                vaccination.getVaccinatedAt(),
                vaccination.getNextDueAt(),
                vaccination.getImageUrl(),
                vaccination.getSource(),
                vaccination.getNote(),
                vaccination.getCreatedAt()
        );
    }
}
