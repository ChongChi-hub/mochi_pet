package com.petcare.pet.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.dto.PetAvatarRequest;
import com.petcare.pet.dto.PetRequest;
import com.petcare.pet.dto.PetResponse;
import com.petcare.pet.repository.PetRepository;
import com.petcare.pet.repository.ReminderRepository;
import com.petcare.user.domain.User;
import com.petcare.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service handling pet profile CRUD, avatar updates, allergen tag normalization, and soft deletion.
 */
@Service
public class PetService {

    private static final BigDecimal MAX_WEIGHT_KG = new BigDecimal("150.00");

    private final PetRepository petRepository;
    private final UserRepository userRepository;
    private final PetAccessPolicy petAccessPolicy;
    private final ReminderRepository reminderRepository;
    private final Clock clock;

    @Autowired
    public PetService(
            PetRepository petRepository,
            UserRepository userRepository,
            PetAccessPolicy petAccessPolicy,
            ReminderRepository reminderRepository
    ) {
        this(petRepository, userRepository, petAccessPolicy, reminderRepository, Clock.systemUTC());
    }

    PetService(
            PetRepository petRepository,
            UserRepository userRepository,
            PetAccessPolicy petAccessPolicy,
            ReminderRepository reminderRepository,
            Clock clock
    ) {
        this.petRepository = petRepository;
        this.userRepository = userRepository;
        this.petAccessPolicy = petAccessPolicy;
        this.reminderRepository = reminderRepository;
        this.clock = clock;
    }

    PetService(
            PetRepository petRepository,
            UserRepository userRepository,
            PetAccessPolicy petAccessPolicy
    ) {
        this(petRepository, userRepository, petAccessPolicy, null, Clock.systemDefaultZone());
    }

    PetService(
            PetRepository petRepository,
            UserRepository userRepository,
            PetAccessPolicy petAccessPolicy,
            Clock clock
    ) {
        this(petRepository, userRepository, petAccessPolicy, null, clock);
    }

    @Transactional(readOnly = true)
    public List<PetResponse> listMyPets(AuthPrincipal principal) {
        petAccessPolicy.requirePrincipal(principal);
        return petRepository.findByOwnerIdAndDeletedAtIsNullOrderByCreatedAtDesc(principal.userId())
                .stream()
                .map(PetResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PetResponse getPet(Long petId, AuthPrincipal principal) {
        Pet pet = petAccessPolicy.requireReadablePet(petId, principal);
        return PetResponse.from(pet);
    }

    @Transactional
    public PetResponse createPet(AuthPrincipal principal, PetRequest request) {
        petAccessPolicy.requirePrincipal(principal);
        User owner = userRepository.findById(principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục"));

        List<String> normalizedTags = validateAndNormalizeRequest(request);

        Pet pet = new Pet();
        pet.setOwner(owner);
        applyFields(pet, request, normalizedTags);
        pet.setCreatedAt(Instant.now(clock));

        return PetResponse.from(petRepository.saveAndFlush(pet));
    }

    @Transactional
    public PetResponse updatePet(Long petId, AuthPrincipal principal, PetRequest request) {
        Pet pet = petAccessPolicy.requireOwnedPet(petId, principal);
        List<String> normalizedTags = validateAndNormalizeRequest(request);

        applyFields(pet, request, normalizedTags);
        return PetResponse.from(petRepository.save(pet));
    }

    @Transactional
    public PetResponse updateAvatar(Long petId, AuthPrincipal principal, PetAvatarRequest request) {
        Pet pet = petAccessPolicy.requireOwnedPet(petId, principal);
        String validatedUrl = InputValidationSupport.validateHttpUrl(request.avatarUrl(), "URL ảnh đại diện");
        pet.setAvatarUrl(validatedUrl);
        return PetResponse.from(petRepository.save(pet));
    }

    @Transactional
    public void deletePet(Long petId, AuthPrincipal principal) {
        Pet pet = petAccessPolicy.requireOwnedPet(petId, principal);
        pet.setDeletedAt(Instant.now(clock));
        petRepository.save(pet);
        if (reminderRepository != null) {
            reminderRepository.cancelPendingByPetId(pet.getId());
        }
    }

    private List<String> validateAndNormalizeRequest(PetRequest request) {
        validateBirthDate(request.birthDate());
        validateWeight(request.weightKg());
        return InputValidationSupport.normalizeAndValidateAllergenTags(request.allergenTags());
    }

    private void validateBirthDate(LocalDate birthDate) {
        if (birthDate != null && birthDate.isAfter(LocalDate.now(clock))) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Ngày sinh không được ở trong tương lai");
        }
    }

    private void validateWeight(BigDecimal weightKg) {
        if (weightKg == null) {
            return;
        }
        if (weightKg.compareTo(BigDecimal.ZERO) <= 0 || weightKg.compareTo(MAX_WEIGHT_KG) > 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Cân nặng phải lớn hơn 0 và không vượt quá 150.00 kg");
        }
    }

    private void applyFields(Pet pet, PetRequest request, List<String> normalizedTags) {
        pet.setName(request.name().trim());
        pet.setSpecies(request.species());
        pet.setBreed(InputValidationSupport.normalizeOptionalText(request.breed()));
        pet.setGender(request.gender());
        pet.setBirthDate(request.birthDate());
        pet.setWeightKg(request.weightKg());
        pet.setCoatType(request.coatType());
        pet.setAllergenTags(normalizedTags);
        pet.setAllergies(InputValidationSupport.normalizeOptionalText(request.allergies()));
        pet.setHealthNotes(InputValidationSupport.normalizeOptionalText(request.healthNotes()));
    }
}
