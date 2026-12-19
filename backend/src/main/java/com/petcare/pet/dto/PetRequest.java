package com.petcare.pet.dto;

import com.petcare.pet.domain.CoatType;
import com.petcare.pet.domain.PetGender;
import com.petcare.pet.domain.PetSpecies;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Payload for creating or updating a customer's pet profile.
 */
public record PetRequest(
        @NotBlank(message = "Pet name is required")
        @Size(max = 150, message = "Pet name must not exceed 150 characters")
        String name,

        @NotNull(message = "Species is required")
        PetSpecies species,

        @Size(max = 120, message = "Breed must not exceed 120 characters")
        String breed,

        PetGender gender,

        LocalDate birthDate,

        @DecimalMin(value = "0.0", inclusive = false, message = "Weight must be greater than 0")
        @DecimalMax(value = "150.00", message = "Weight must not exceed 150.00 kg")
        @Digits(integer = 3, fraction = 2, message = "Weight must have at most 3 integer digits and 2 decimal places")
        BigDecimal weightKg,

        CoatType coatType,

        List<String> allergenTags,

        String allergies,

        String healthNotes
) {
}
