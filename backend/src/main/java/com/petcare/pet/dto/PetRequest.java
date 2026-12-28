package com.petcare.pet.dto;

import com.petcare.pet.domain.CoatType;
import com.petcare.pet.domain.PetGender;
import com.petcare.common.domain.PetSpecies;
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
        @NotBlank(message = "Tên thú cưng không được để trống")
        @Size(max = 150, message = "Tên thú cưng không được vượt quá 150 ký tự")
        String name,

        @NotNull(message = "Loài thú cưng không được để trống")
        PetSpecies species,

        @Size(max = 120, message = "Giống thú cưng không được vượt quá 120 ký tự")
        String breed,

        PetGender gender,

        LocalDate birthDate,

        @DecimalMin(value = "0.0", inclusive = false, message = "Cân nặng phải lớn hơn 0")
        @DecimalMax(value = "150.00", message = "Cân nặng không được vượt quá 150.00 kg")
        @Digits(integer = 3, fraction = 2, message = "Cân nặng chỉ được có tối đa 3 chữ số phần nguyên và 2 chữ số thập phân")
        BigDecimal weightKg,

        CoatType coatType,

        List<String> allergenTags,

        String allergies,

        String healthNotes
) {
}
