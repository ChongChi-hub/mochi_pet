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
        @NotBlank(message = "Tên vắc-xin không được để trống")
        @Size(max = 150, message = "Tên vắc-xin không được vượt quá 150 ký tự")
        String vaccineName,

        @NotNull(message = "Loại tiêm phòng không được để trống")
        VaccinationType type,

        @NotNull(message = "Ngày tiêm không được để trống")
        LocalDate vaccinatedAt,

        LocalDate nextDueAt,

        String imageUrl,

        VaccinationSource source,

        String note
) {
}
