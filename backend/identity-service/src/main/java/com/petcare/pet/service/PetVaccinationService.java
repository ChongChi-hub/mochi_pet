package com.petcare.pet.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.domain.PetVaccination;
import com.petcare.pet.domain.Reminder;
import com.petcare.pet.domain.ReminderChannel;
import com.petcare.pet.domain.ReminderStatus;
import com.petcare.pet.domain.VaccinationSource;
import com.petcare.pet.domain.VaccinationType;
import com.petcare.pet.dto.PetReminderResponse;
import com.petcare.pet.dto.ScheduledReminderSummary;
import com.petcare.pet.dto.VaccinationRequest;
import com.petcare.pet.dto.VaccinationResponse;
import com.petcare.pet.repository.PetVaccinationRepository;
import com.petcare.pet.repository.ReminderRepository;
import com.petcare.user.domain.User;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service handling pet vaccination/deworming records, next-due calculation, and automated reminders.
 */
@Service
public class PetVaccinationService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final List<Long> REMINDER_LEAD_DAYS = List.of(3L, 1L);
    private static final List<ReminderChannel> REMINDER_CHANNELS =
            List.of(ReminderChannel.EMAIL, ReminderChannel.IN_APP);
    private static final List<ReminderStatus> ACTIVE_REMINDER_STATUSES =
            List.of(ReminderStatus.PENDING, ReminderStatus.SENT);

    private final PetVaccinationRepository petVaccinationRepository;
    private final PetAccessPolicy petAccessPolicy;
    private final ReminderRepository reminderRepository;
    private final Clock clock;

    @Autowired
    public PetVaccinationService(
            PetVaccinationRepository petVaccinationRepository,
            PetAccessPolicy petAccessPolicy,
            ReminderRepository reminderRepository
    ) {
        this(petVaccinationRepository, petAccessPolicy, reminderRepository, Clock.systemUTC());
    }

    PetVaccinationService(
            PetVaccinationRepository petVaccinationRepository,
            PetAccessPolicy petAccessPolicy,
            ReminderRepository reminderRepository,
            Clock clock
    ) {
        this.petVaccinationRepository = petVaccinationRepository;
        this.petAccessPolicy = petAccessPolicy;
        this.reminderRepository = reminderRepository;
        this.clock = clock;
    }

    PetVaccinationService(
            PetVaccinationRepository petVaccinationRepository,
            PetAccessPolicy petAccessPolicy
    ) {
        this(petVaccinationRepository, petAccessPolicy, null, Clock.systemDefaultZone());
    }

    PetVaccinationService(
            PetVaccinationRepository petVaccinationRepository,
            PetAccessPolicy petAccessPolicy,
            Clock clock
    ) {
        this(petVaccinationRepository, petAccessPolicy, null, clock);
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

        PetVaccination saved = petVaccinationRepository.saveAndFlush(vaccination);
        scheduleRemindersForVaccination(saved);
        return VaccinationResponse.from(saved);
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
        PetVaccination saved = petVaccinationRepository.saveAndFlush(vaccination);
        if (reminderRepository != null) {
            reminderRepository.cancelPendingByVaccinationId(saved.getId());
            PetVaccination managed = petVaccinationRepository.findById(saved.getId()).orElse(saved);
            scheduleRemindersForVaccination(managed);
            return VaccinationResponse.from(managed);
        }
        return VaccinationResponse.from(saved);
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
        LocalDate today = LocalDate.now(clock.withZone(VN_ZONE));
        List<PetVaccination> vaccinations = petVaccinationRepository
                .findByPetIdAndNextDueAtIsNotNullOrderByNextDueAtAscIdAsc(pet.getId());
        if (vaccinations.isEmpty()) {
            return List.of();
        }
        Map<Long, List<ScheduledReminderSummary>> scheduledByVaccinationId = reminderRepository == null
                ? Map.of()
                : reminderRepository.findByPetIdOrderByRemindAtAscIdAsc(pet.getId())
                        .stream()
                        .collect(Collectors.groupingBy(
                                reminder -> reminder.getVaccination().getId(),
                                Collectors.mapping(ScheduledReminderSummary::from, Collectors.toList())
                        ));
        return vaccinations.stream()
                .map(vaccination -> PetReminderResponse.from(
                        vaccination,
                        today,
                        scheduledByVaccinationId.getOrDefault(vaccination.getId(), List.of())
                ))
                .toList();
    }

    private void scheduleRemindersForVaccination(PetVaccination vaccination) {
        LocalDate nextDueAt = vaccination.getNextDueAt();
        if (nextDueAt == null || reminderRepository == null) {
            return;
        }
        LocalDate today = LocalDate.now(clock.withZone(VN_ZONE));
        Instant createdAt = Instant.now(clock);
        Pet pet = vaccination.getPet();
        User owner = pet.getOwner();

        for (long leadDays : REMINDER_LEAD_DAYS) {
            LocalDate remindDate = nextDueAt.minusDays(leadDays);
            if (remindDate.isBefore(today)) {
                continue;
            }
            Instant remindAt = remindDate.atTime(9, 0).atZone(VN_ZONE).toInstant();
            for (ReminderChannel channel : REMINDER_CHANNELS) {
                boolean alreadyActive = reminderRepository.existsByVaccinationIdAndRemindAtAndChannelAndStatusIn(
                        vaccination.getId(),
                        remindAt,
                        channel,
                        ACTIVE_REMINDER_STATUSES
                );
                if (!alreadyActive) {
                    Reminder reminder = new Reminder();
                    reminder.setUser(owner);
                    reminder.setPet(pet);
                    reminder.setVaccination(vaccination);
                    reminder.setRemindAt(remindAt);
                    reminder.setChannel(channel);
                    reminder.setStatus(ReminderStatus.PENDING);
                    reminder.setCreatedAt(createdAt);
                    reminderRepository.save(reminder);
                }
            }
        }
    }

    private PetVaccination findOwnedVaccination(Long vaccinationId, Long petId) {
        return petVaccinationRepository.findByIdAndPetId(vaccinationId, petId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch sử tiêm phòng"));
    }

    private void applyFields(PetVaccination vaccination, VaccinationRequest request) {
        LocalDate nextDueAt = resolveNextDueAt(request.type(), request.vaccinatedAt(), request.nextDueAt());
        String imageUrl = InputValidationSupport.validateOptionalHttpUrl(request.imageUrl(), "URL hình ảnh");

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
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Ngày hẹn tiêm tiếp theo không được trước ngày đã tiêm");
        }
        return nextDueAt;
    }
}
