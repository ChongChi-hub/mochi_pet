package com.petcare.pet.dto;

import com.petcare.pet.domain.PetVaccination;
import com.petcare.pet.domain.VaccinationType;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Upcoming or overdue preventive care reminder derived from a vaccination record's {@code nextDueAt}.
 */
public record PetReminderResponse(
        Long vaccinationId,
        String vaccineName,
        VaccinationType type,
        LocalDate nextDueAt,
        long daysRemaining,
        String status,
        List<ScheduledReminderSummary> scheduledReminders
) {
    public static PetReminderResponse from(PetVaccination vaccination, LocalDate today) {
        return from(vaccination, today, List.of());
    }

    public static PetReminderResponse from(
            PetVaccination vaccination,
            LocalDate today,
            List<ScheduledReminderSummary> scheduledReminders
    ) {
        LocalDate nextDueAt = vaccination.getNextDueAt();
        long daysRemaining = ChronoUnit.DAYS.between(today, nextDueAt);
        String status;
        if (daysRemaining < 0) {
            status = "OVERDUE";
        } else if (daysRemaining <= 7) {
            status = "DUE_SOON";
        } else {
            status = "UPCOMING";
        }
        return new PetReminderResponse(
                vaccination.getId(),
                vaccination.getVaccineName(),
                vaccination.getType(),
                nextDueAt,
                daysRemaining,
                status,
                scheduledReminders == null ? List.of() : List.copyOf(scheduledReminders)
        );
    }
}
