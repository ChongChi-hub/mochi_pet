package com.petcare.pet.dto;

import com.petcare.pet.domain.CoatType;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.domain.PetGender;
import com.petcare.common.domain.PetSpecies;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Public representation of an active pet profile.
 */
public record PetResponse(
        Long id,
        Long ownerId,
        String name,
        PetSpecies species,
        String breed,
        PetGender gender,
        LocalDate birthDate,
        BigDecimal weightKg,
        CoatType coatType,
        List<String> allergenTags,
        String allergies,
        String healthNotes,
        String avatarUrl,
        Instant createdAt
) {
    public static PetResponse from(Pet pet) {
        return new PetResponse(
                pet.getId(),
                pet.getOwner().getId(),
                pet.getName(),
                pet.getSpecies(),
                pet.getBreed(),
                pet.getGender(),
                pet.getBirthDate(),
                pet.getWeightKg(),
                pet.getCoatType(),
                List.copyOf(pet.getAllergenTags()),
                pet.getAllergies(),
                pet.getHealthNotes(),
                pet.getAvatarUrl(),
                pet.getCreatedAt()
        );
    }
}
