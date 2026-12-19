package com.petcare.pet.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.domain.PetVaccination;
import com.petcare.pet.domain.VaccinationSource;
import com.petcare.pet.domain.VaccinationType;
import com.petcare.pet.dto.PetReminderResponse;
import com.petcare.pet.dto.VaccinationRequest;
import com.petcare.pet.dto.VaccinationResponse;
import com.petcare.pet.repository.PetVaccinationRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service handling pet vaccination/deworming records, next-due calculation, and reminder previews.
 */
@Service
public class PetVaccinationService {

    private final PetVaccinationRepository petVaccinationRepository;
    private final PetAccessPolicy petAccessPolicy;
    private final Clock clock;

    @Autowired
    public PetVaccinationService(
            PetVaccinationRepository petVaccinationRepository,
            PetAccessPolicy petAccessPolicy
    ) {
        this(petVaccinationRepository, petAccessPolicy, Clock.systemDefaultZone());
    }

    PetVaccinationService(
            PetVaccinationRepository petVaccinationRepository,
            PetAccessPolicy petAccessPolicy,
            Clock clock
    ) {
        this.petVaccinationRepository = petVaccinationRepository;
        this.petAccessPolicy = petAccessPolicy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<VaccinationResponse> listVaccinations(Long petId, AuthPrincipal principal) {
        Pet pet = petAccessPolicy.requireOwnedPet(petId, principal);
        return petVaccinationRepository.findByPetIdOrderByVaccinatedAtDescIdDesc(pet.getId())
                .stream()
                .map(VaccinationResponse::from)
                .toList();
    }

    @Transactional
    public VaccinationResponse createVaccination(Long petId, AuthPrincipal principal, VaccinationRequest request) {
        Pet pet = petAccessPolicy.requireOwnedPet(petId, principal);

        PetVaccination vaccination = new PetVaccination();
        vaccination.setPet(pet);
        applyFields(vaccination, request);
        vaccination.setCreatedAt(Instant.now(clock));

        return VaccinationResponse.from(petVaccinationRepository.saveAndFlush(vaccination));
    }

    @Transactional
    public VaccinationResponse updateVaccination(
            Long petId,
            Long vaccinationId,
            AuthPrincipal principal,
            VaccinationRequest request
    ) {
        Pet pet = petAccessPolicy.requireOwnedPet(petId, principal);
        PetVaccination vaccination = findOwnedVaccination(vaccinationId, pet.getId());

        applyFields(vaccination, request);
        return VaccinationResponse.from(petVaccinationRepository.save(vaccination));
    }

    @Transactional
    public void deleteVaccination(Long petId, Long vaccinationId, AuthPrincipal principal) {
        Pet pet = petAccessPolicy.requireOwnedPet(petId, principal);
        PetVaccination vaccination = findOwnedVaccination(vaccinationId, pet.getId());
        petVaccinationRepository.delete(vaccination);
    }

    @Transactional(readOnly = true)
    public List<PetReminderResponse> listReminders(Long petId, AuthPrincipal principal) {
        Pet pet = petAccessPolicy.requireOwnedPet(petId, principal);
        LocalDate today = LocalDate.now(clock);
        return petVaccinationRepository.findByPetIdAndNextDueAtIsNotNullOrderByNextDueAtAscIdAsc(pet.getId())
                .stream()
                .map(vaccination -> PetReminderResponse.from(vaccination, today))
                .toList();
    }

    private PetVaccination findOwnedVaccination(Long vaccinationId, Long petId) {
        return petVaccinationRepository.findByIdAndPetId(vaccinationId, petId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Vaccination record not found"));
    }

    private void applyFields(PetVaccination vaccination, VaccinationRequest request) {
        LocalDate nextDueAt = resolveNextDueAt(request.type(), request.vaccinatedAt(), request.nextDueAt());
        String imageUrl = InputValidationSupport.validateOptionalHttpUrl(request.imageUrl(), "Image URL");

        vaccination.setVaccineName(request.vaccineName().trim());
        vaccination.setType(request.type());
        vaccination.setVaccinatedAt(request.vaccinatedAt());
        vaccination.setNextDueAt(nextDueAt);
        vaccination.setImageUrl(imageUrl);
        vaccination.setSource(request.source() != null ? request.source() : VaccinationSource.MANUAL);
        vaccination.setNote(InputValidationSupport.normalizeOptionalText(request.note()));
    }

    private LocalDate resolveNextDueAt(VaccinationType type, LocalDate vaccinatedAt, LocalDate nextDueAt) {
        if (nextDueAt == null) {
            return switch (type) {
                case DEWORMING -> vaccinatedAt.plusMonths(3);
                case VACCINE -> vaccinatedAt.plusYears(1);
            };
        }
        if (nextDueAt.isBefore(vaccinatedAt)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Next due date cannot be before vaccinated date");
        }
        return nextDueAt;
    }
}
