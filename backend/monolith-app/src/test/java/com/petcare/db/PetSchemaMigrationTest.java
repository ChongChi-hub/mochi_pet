package com.petcare.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petcare.common.domain.AllergenTag;
import com.petcare.pet.domain.CoatType;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.domain.PetGender;
import com.petcare.common.domain.PetSpecies;
import com.petcare.pet.domain.PetVaccination;
import com.petcare.pet.domain.VaccinationSource;
import com.petcare.pet.domain.VaccinationType;
import com.petcare.pet.repository.PetRepository;
import com.petcare.pet.repository.PetVaccinationRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

class PetSchemaMigrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private PetVaccinationRepository petVaccinationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void flywayAppliesV4MigrationAndCreatesPetTablesAndIndexes() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("1", "2", "3", "4");

        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN ('pets', 'pet_vaccinations')
                """,
                String.class
        );
        assertThat(tables).containsExactlyInAnyOrder("pets", "pet_vaccinations");

        List<String> indexes = jdbcTemplate.queryForList(
                """
                SELECT indexname FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname IN (
                      'idx_pets_owner_active',
                      'idx_pets_allergen_tags',
                      'idx_pet_vaccinations_pet_date'
                  )
                """,
                String.class
        );
        assertThat(indexes).containsExactlyInAnyOrder(
                "idx_pets_owner_active",
                "idx_pets_allergen_tags",
                "idx_pet_vaccinations_pet_date"
        );

        String ginIndexDef = jdbcTemplate.queryForObject(
                """
                SELECT indexdef FROM pg_indexes
                WHERE schemaname = 'public' AND indexname = 'idx_pets_allergen_tags'
                """,
                String.class
        );
        assertThat(ginIndexDef).containsIgnoringCase("USING gin");
    }

    @Test
    @Transactional
    void petEntityPersistsTextArrayAllergenTagsAndRepositoryFiltersSoftDeletedPets() {
        assertThat(AllergenTag.values()).containsExactlyInAnyOrder(
                AllergenTag.CHICKEN,
                AllergenTag.BEEF,
                AllergenTag.PORK,
                AllergenTag.FISH,
                AllergenTag.SEAFOOD,
                AllergenTag.DAIRY,
                AllergenTag.EGG,
                AllergenTag.GRAIN,
                AllergenTag.SOY,
                AllergenTag.LAMB
        );

        User owner = createCustomer("pet.owner1@petcare.local", "Owner One");
        User otherOwner = createCustomer("pet.owner2@petcare.local", "Owner Two");

        Instant baseTime = Instant.now();

        Pet olderPet = new Pet();
        olderPet.setOwner(owner);
        olderPet.setName("Mochi");
        olderPet.setSpecies(PetSpecies.DOG);
        olderPet.setBreed("Poodle");
        olderPet.setGender(PetGender.FEMALE);
        olderPet.setBirthDate(LocalDate.of(2023, 5, 10));
        olderPet.setWeightKg(new BigDecimal("4.50"));
        olderPet.setCoatType(CoatType.CURLY);
        olderPet.setAllergenTags(List.of(AllergenTag.CHICKEN.name(), AllergenTag.GRAIN.name()));
        olderPet.setAllergies("Dị ứng thịt gà và ngũ cốc");
        olderPet.setHealthNotes("Nhạy cảm khi sấy nóng");
        olderPet.setCreatedAt(baseTime.minusSeconds(60));
        olderPet = petRepository.saveAndFlush(olderPet);

        Pet newerPet = new Pet();
        newerPet.setOwner(owner);
        newerPet.setName("Bông");
        newerPet.setSpecies(PetSpecies.CAT);
        newerPet.setBreed("British Shorthair");
        newerPet.setGender(PetGender.MALE);
        newerPet.setWeightKg(new BigDecimal("3.80"));
        newerPet.setCoatType(CoatType.SHORT);
        newerPet.setAllergenTags(List.of());
        newerPet.setCreatedAt(baseTime);
        newerPet = petRepository.saveAndFlush(newerPet);

        Pet deletedPet = new Pet();
        deletedPet.setOwner(owner);
        deletedPet.setName("Deleted Pet");
        deletedPet.setSpecies(PetSpecies.OTHER);
        deletedPet.setDeletedAt(baseTime);
        deletedPet = petRepository.saveAndFlush(deletedPet);

        Pet otherUsersPet = new Pet();
        otherUsersPet.setOwner(otherOwner);
        otherUsersPet.setName("Lucky");
        otherUsersPet.setSpecies(PetSpecies.DOG);
        otherUsersPet = petRepository.saveAndFlush(otherUsersPet);

        entityManager.clear();

        Pet reloaded = petRepository.findByIdAndDeletedAtIsNull(olderPet.getId()).orElseThrow();
        assertThat(reloaded.getAllergenTags())
                .containsExactly(AllergenTag.CHICKEN.name(), AllergenTag.GRAIN.name());
        assertThat(reloaded.getWeightKg()).isEqualByComparingTo("4.50");
        assertThat(reloaded.getCoatType()).isEqualTo(CoatType.CURLY);

        List<Long> matchedIds = jdbcTemplate.queryForList(
                "SELECT id FROM pets WHERE allergen_tags @> ARRAY['CHICKEN']::text[] AND deleted_at IS NULL",
                Long.class
        );
        assertThat(matchedIds).contains(olderPet.getId()).doesNotContain(newerPet.getId());

        List<Pet> ownersActivePets = petRepository
                .findByOwnerIdAndDeletedAtIsNullOrderByCreatedAtDesc(owner.getId());
        assertThat(ownersActivePets)
                .extracting(Pet::getId)
                .containsExactly(newerPet.getId(), olderPet.getId());

        assertThat(petRepository.findByIdAndDeletedAtIsNull(deletedPet.getId())).isEmpty();
        assertThat(petRepository.findByIdAndOwnerIdAndDeletedAtIsNull(olderPet.getId(), owner.getId()))
                .isPresent();
        assertThat(petRepository.findByIdAndOwnerIdAndDeletedAtIsNull(olderPet.getId(), otherOwner.getId()))
                .isEmpty();
        assertThat(petRepository.findByIdAndOwnerIdAndDeletedAtIsNull(deletedPet.getId(), owner.getId()))
                .isEmpty();
        assertThat(petRepository.findByIdAndOwnerIdAndDeletedAtIsNull(otherUsersPet.getId(), otherOwner.getId()))
                .isPresent();
    }

    @Test
    @Transactional
    void petVaccinationRepositoryOrdersByVaccinatedAtDescIdDescAndFiltersByPet() {
        User owner = createCustomer("vacc.owner@petcare.local", "Vaccination Owner");

        Pet pet = new Pet();
        pet.setOwner(owner);
        pet.setName("Kiki");
        pet.setSpecies(PetSpecies.DOG);
        pet = petRepository.saveAndFlush(pet);

        Pet otherPet = new Pet();
        otherPet.setOwner(owner);
        otherPet.setName("Mimi");
        otherPet.setSpecies(PetSpecies.CAT);
        otherPet = petRepository.saveAndFlush(otherPet);

        PetVaccination oldVaccine = new PetVaccination();
        oldVaccine.setPet(pet);
        oldVaccine.setVaccineName("Rabies");
        oldVaccine.setType(VaccinationType.VACCINE);
        oldVaccine.setVaccinatedAt(LocalDate.of(2025, 1, 10));
        oldVaccine.setNextDueAt(LocalDate.of(2026, 1, 10));
        oldVaccine.setSource(VaccinationSource.MANUAL);
        oldVaccine = petVaccinationRepository.saveAndFlush(oldVaccine);

        PetVaccination sameDayFirst = new PetVaccination();
        sameDayFirst.setPet(pet);
        sameDayFirst.setVaccineName("5-in-1");
        sameDayFirst.setType(VaccinationType.VACCINE);
        sameDayFirst.setVaccinatedAt(LocalDate.of(2025, 6, 1));
        sameDayFirst.setNextDueAt(LocalDate.of(2026, 6, 1));
        sameDayFirst.setSource(VaccinationSource.OCR);
        sameDayFirst = petVaccinationRepository.saveAndFlush(sameDayFirst);

        PetVaccination sameDaySecond = new PetVaccination();
        sameDaySecond.setPet(pet);
        sameDaySecond.setVaccineName("Deworming");
        sameDaySecond.setType(VaccinationType.DEWORMING);
        sameDaySecond.setVaccinatedAt(LocalDate.of(2025, 6, 1));
        sameDaySecond.setNextDueAt(LocalDate.of(2025, 9, 1));
        sameDaySecond.setSource(VaccinationSource.MANUAL);
        sameDaySecond.setNote("Tẩy giun định kỳ");
        sameDaySecond = petVaccinationRepository.saveAndFlush(sameDaySecond);

        List<PetVaccination> ordered = petVaccinationRepository
                .findByPetIdOrderByVaccinatedAtDescIdDesc(pet.getId());
        assertThat(ordered)
                .extracting(PetVaccination::getId)
                .containsExactly(sameDaySecond.getId(), sameDayFirst.getId(), oldVaccine.getId());

        assertThat(petVaccinationRepository.findByIdAndPetId(oldVaccine.getId(), pet.getId()))
                .isPresent();
        assertThat(petVaccinationRepository.findByIdAndPetId(oldVaccine.getId(), otherPet.getId()))
                .isEmpty();
    }

    @Test
    void schemaCheckConstraintsRejectInvalidSpeciesWeightAndNextDueDate() {
        User owner = createCustomer("check.owner@petcare.local", "Check Owner");
        Long ownerId = owner.getId();
        try {
            Pet pet = new Pet();
            pet.setOwner(owner);
            pet.setName("Check Pet");
            pet.setSpecies(PetSpecies.DOG);
            pet = petRepository.saveAndFlush(pet);
            Long petId = pet.getId();

            assertThatThrownBy(() -> jdbcTemplate.update(
                    "INSERT INTO pets (owner_id, name, species) VALUES (?, ?, ?)",
                    ownerId, "Bad Species", "BIRD"
            )).isInstanceOf(DataIntegrityViolationException.class);

            assertThatThrownBy(() -> jdbcTemplate.update(
                    "INSERT INTO pets (owner_id, name, species, weight_kg) VALUES (?, ?, ?, ?)",
                    ownerId, "Bad Weight", "DOG", new BigDecimal("0.00")
            )).isInstanceOf(DataIntegrityViolationException.class);

            assertThatThrownBy(() -> jdbcTemplate.update(
                    "INSERT INTO pets (owner_id, name, species, weight_kg) VALUES (?, ?, ?, ?)",
                    ownerId, "Overweight", "DOG", new BigDecimal("150.01")
            )).isInstanceOf(DataIntegrityViolationException.class);

            assertThatThrownBy(() -> jdbcTemplate.update(
                    """
                    INSERT INTO pet_vaccinations (pet_id, vaccine_name, type, vaccinated_at, next_due_at)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    petId, "Invalid Due", "VACCINE", LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 1)
            )).isInstanceOf(DataIntegrityViolationException.class);
        } finally {
            userRepository.deleteById(ownerId);
        }
    }

    private User createCustomer(String email, String fullName) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        user.setFullName(fullName);
        user.setRole(UserRole.CUSTOMER);
        user.setStatus(UserStatus.ACTIVE);
        return userRepository.saveAndFlush(user);
    }
}
