package com.petcare.pet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.security.JwtService;
import com.petcare.pet.domain.CoatType;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.domain.PetGender;
import com.petcare.pet.repository.PetRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class PetIntegrationTest extends AbstractIntegrationTest {

    private static final String PETS_ENDPOINT = "/api/v1/pets";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUpTestData() {
        if (createdUserIds.isEmpty()) {
            return;
        }
        String placeholders = String.join(",", createdUserIds.stream().map(id -> "?").toList());
        Object[] args = createdUserIds.toArray();
        jdbcTemplate.update("DELETE FROM pets WHERE owner_id IN (" + placeholders + ")", args);
        jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", args);
        createdUserIds.clear();
    }

    @Test
    void customer_canCreateListUpdateAndSoftDeleteOwnPet_withDeduplicatedAllergenTags() throws Exception {
        mockMvc.perform(get(PETS_ENDPOINT))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        TestUser customer = createTestUser("pet.crud@petcare.local", "Pet Owner", UserRole.CUSTOMER);

        Map<String, Object> createFirstPayload = new LinkedHashMap<>();
        createFirstPayload.put("name", "  Mochi  ");
        createFirstPayload.put("species", "DOG");
        createFirstPayload.put("breed", "Poodle");
        createFirstPayload.put("gender", "FEMALE");
        createFirstPayload.put("birthDate", "2023-05-10");
        createFirstPayload.put("weightKg", new BigDecimal("4.50"));
        createFirstPayload.put("coatType", "CURLY");
        createFirstPayload.put("allergenTags", List.of("CHICKEN", "GRAIN", "CHICKEN", "FISH", "GRAIN"));
        createFirstPayload.put("allergies", "Dị ứng thịt gà");
        createFirstPayload.put("healthNotes", "Nhạy cảm khi sấy nóng");

        MvcResult createFirstResult = mockMvc.perform(post(PETS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createFirstPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.ownerId").value(customer.user().getId()))
                .andExpect(jsonPath("$.data.name").value("Mochi"))
                .andExpect(jsonPath("$.data.species").value("DOG"))
                .andExpect(jsonPath("$.data.breed").value("Poodle"))
                .andExpect(jsonPath("$.data.gender").value("FEMALE"))
                .andExpect(jsonPath("$.data.birthDate").value("2023-05-10"))
                .andExpect(jsonPath("$.data.weightKg").value(4.5))
                .andExpect(jsonPath("$.data.coatType").value("CURLY"))
                .andExpect(jsonPath("$.data.allergenTags[0]").value("CHICKEN"))
                .andExpect(jsonPath("$.data.allergenTags[1]").value("GRAIN"))
                .andExpect(jsonPath("$.data.allergenTags[2]").value("FISH"))
                .andExpect(jsonPath("$.data.allergenTags.length()").value(3))
                .andExpect(jsonPath("$.data.allergies").value("Dị ứng thịt gà"))
                .andExpect(jsonPath("$.data.healthNotes").value("Nhạy cảm khi sấy nóng"))
                .andExpect(jsonPath("$.data.avatarUrl").isEmpty())
                .andReturn();

        Long firstPetId = readDataId(createFirstResult);

        // Ensure distinct created_at ordering for list endpoint
        jdbcTemplate.update(
                "UPDATE pets SET created_at = ? WHERE id = ?",
                Timestamp.from(Instant.now().minusSeconds(30)),
                firstPetId
        );

        Map<String, Object> createSecondPayload = Map.of(
                "name", "Bông",
                "species", "CAT"
        );

        MvcResult createSecondResult = mockMvc.perform(post(PETS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createSecondPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Bông"))
                .andExpect(jsonPath("$.data.species").value("CAT"))
                .andExpect(jsonPath("$.data.allergenTags.length()").value(0))
                .andReturn();

        Long secondPetId = readDataId(createSecondResult);

        mockMvc.perform(get(PETS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(secondPetId))
                .andExpect(jsonPath("$.data[1].id").value(firstPetId));

        mockMvc.perform(get(PETS_ENDPOINT + "/" + firstPetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(firstPetId))
                .andExpect(jsonPath("$.data.name").value("Mochi"));

        Map<String, Object> updatePayload = new LinkedHashMap<>();
        updatePayload.put("name", "Mochi Updated");
        updatePayload.put("species", "DOG");
        updatePayload.put("breed", "Toy Poodle");
        updatePayload.put("gender", "MALE");
        updatePayload.put("birthDate", "2023-05-11");
        updatePayload.put("weightKg", new BigDecimal("5.25"));
        updatePayload.put("coatType", "LONG");
        updatePayload.put("allergenTags", List.of("BEEF", "BEEF", "DAIRY"));
        updatePayload.put("allergies", "Không dùng sữa bò");
        updatePayload.put("healthNotes", "Khỏe mạnh");

        mockMvc.perform(put(PETS_ENDPOINT + "/" + firstPetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Mochi Updated"))
                .andExpect(jsonPath("$.data.breed").value("Toy Poodle"))
                .andExpect(jsonPath("$.data.gender").value("MALE"))
                .andExpect(jsonPath("$.data.coatType").value("LONG"))
                .andExpect(jsonPath("$.data.weightKg").value(5.25))
                .andExpect(jsonPath("$.data.allergenTags[0]").value("BEEF"))
                .andExpect(jsonPath("$.data.allergenTags[1]").value("DAIRY"))
                .andExpect(jsonPath("$.data.allergenTags.length()").value(2));

        mockMvc.perform(put(PETS_ENDPOINT + "/" + firstPetId + "/avatar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "avatarUrl", "ftp://invalid.local/mochi.png"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(put(PETS_ENDPOINT + "/" + firstPetId + "/avatar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "avatarUrl", "https://res.cloudinary.com/demo-cloud/image/upload/v1/mochi-pet/pets/mochi.png"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.avatarUrl")
                        .value("https://res.cloudinary.com/demo-cloud/image/upload/v1/mochi-pet/pets/mochi.png"));

        Pet persisted = petRepository.findById(firstPetId).orElseThrow();
        assertThat(persisted.getName()).isEqualTo("Mochi Updated");
        assertThat(persisted.getGender()).isEqualTo(PetGender.MALE);
        assertThat(persisted.getCoatType()).isEqualTo(CoatType.LONG);
        assertThat(persisted.getWeightKg()).isEqualByComparingTo("5.25");
        assertThat(persisted.getAllergenTags()).containsExactly("BEEF", "DAIRY");
        assertThat(persisted.getAvatarUrl())
                .isEqualTo("https://res.cloudinary.com/demo-cloud/image/upload/v1/mochi-pet/pets/mochi.png");

        mockMvc.perform(delete(PETS_ENDPOINT + "/" + firstPetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        Pet softDeleted = petRepository.findById(firstPetId).orElseThrow();
        assertThat(softDeleted.getDeletedAt()).isNotNull();
        assertThat(petRepository.findByIdAndDeletedAtIsNull(firstPetId)).isEmpty();

        mockMvc.perform(get(PETS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(secondPetId));

        mockMvc.perform(get(PETS_ENDPOINT + "/" + firstPetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void customer_cannotViewUpdateOrDeleteOtherUsersOrSoftDeletedPet_returns404() throws Exception {
        TestUser ownerA = createTestUser("pet.owner.a@petcare.local", "Owner A", UserRole.CUSTOMER);
        TestUser ownerB = createTestUser("pet.owner.b@petcare.local", "Owner B", UserRole.CUSTOMER);

        Long activePetId = createPetForCustomer(ownerA.accessToken(), "Luna", "CAT");
        Long deletedPetId = createPetForCustomer(ownerA.accessToken(), "Old Buddy", "DOG");

        mockMvc.perform(delete(PETS_ENDPOINT + "/" + deletedPetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken()))
                .andExpect(status().isOk());

        // Cross-owner access must return 404 NOT_FOUND on all endpoints
        mockMvc.perform(get(PETS_ENDPOINT + "/" + activePetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerB.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(put(PETS_ENDPOINT + "/" + activePetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Hijacked", "species", "CAT"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(put(PETS_ENDPOINT + "/" + activePetId + "/avatar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("avatarUrl", "https://cdn.petcare.local/a.png"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(delete(PETS_ENDPOINT + "/" + activePetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerB.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Soft-deleted pet access by original owner must also return 404 NOT_FOUND
        mockMvc.perform(get(PETS_ENDPOINT + "/" + deletedPetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(put(PETS_ENDPOINT + "/" + deletedPetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Revive", "species", "DOG"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(put(PETS_ENDPOINT + "/" + deletedPetId + "/avatar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("avatarUrl", "https://cdn.petcare.local/b.png"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(delete(PETS_ENDPOINT + "/" + deletedPetId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void validation_rejectsInvalidWeightOrFutureBirthDate_with400() throws Exception {
        TestUser customer = createTestUser("pet.validation@petcare.local", "Validator", UserRole.CUSTOMER);

        List<Map<String, Object>> invalidPayloads = List.of(
                Map.of("name", "   ", "species", "DOG"),
                Map.of("name", "Zero Weight", "species", "DOG", "weightKg", new BigDecimal("0.00")),
                Map.of("name", "Negative Weight", "species", "DOG", "weightKg", new BigDecimal("-1.20")),
                Map.of("name", "Overweight", "species", "DOG", "weightKg", new BigDecimal("150.01")),
                Map.of("name", "Future Pet", "species", "CAT", "birthDate", LocalDate.now(ZoneOffset.UTC).plusDays(1).toString()),
                Map.of("name", "Bad Tag", "species", "DOG", "allergenTags", List.of("CHICKEN", "PEANUT"))
        );

        for (Map<String, Object> payload : invalidPayloads) {
            mockMvc.perform(post(PETS_ENDPOINT)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(payload)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }

        // Valid boundary values succeed
        mockMvc.perform(post(PETS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Boundary Pet",
                                "species", "OTHER",
                                "weightKg", new BigDecimal("150.00"),
                                "birthDate", LocalDate.now(ZoneOffset.UTC).toString()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.species").value("OTHER"));
    }

    @Test
    void rbac_adminCanReadPet_whileSalesAndGroomerDenied403UntilLinkedBookingExists() throws Exception {
        TestUser customer = createTestUser("pet.rbac.customer@petcare.local", "Customer", UserRole.CUSTOMER);
        TestUser admin = createTestUser("pet.rbac.admin@petcare.local", "Admin", UserRole.ADMIN);
        TestUser sales = createTestUser("pet.rbac.sales@petcare.local", "Sales", UserRole.SALES);
        TestUser groomer = createTestUser("pet.rbac.groomer@petcare.local", "Groomer", UserRole.GROOMER);

        Long petId = createPetForCustomer(customer.accessToken(), "Milo", "DOG");

        mockMvc.perform(get(PETS_ENDPOINT + "/" + petId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(petId))
                .andExpect(jsonPath("$.data.name").value("Milo"));

        mockMvc.perform(get(PETS_ENDPOINT + "/999999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        for (TestUser staff : List.of(sales, groomer)) {
            mockMvc.perform(get(PETS_ENDPOINT + "/" + petId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + staff.accessToken()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        }

        for (TestUser nonCustomer : List.of(admin, sales, groomer)) {
            mockMvc.perform(get(PETS_ENDPOINT)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonCustomer.accessToken()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(post(PETS_ENDPOINT)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonCustomer.accessToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("name", "Staff Pet", "species", "CAT"))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(put(PETS_ENDPOINT + "/" + petId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonCustomer.accessToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("name", "Staff Edit", "species", "DOG"))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(delete(PETS_ENDPOINT + "/" + petId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonCustomer.accessToken()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(put(PETS_ENDPOINT + "/" + petId + "/avatar")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonCustomer.accessToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "avatarUrl", "https://cdn.petcare.local/staff.png"
                            ))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        }
    }

    private Long createPetForCustomer(String accessToken, String name, String species) throws Exception {
        MvcResult result = mockMvc.perform(post(PETS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name, "species", species))))
                .andExpect(status().isCreated())
                .andReturn();
        return readDataId(result);
    }

    private Long readDataId(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("data").get("id").asLong();
    }

    private TestUser createTestUser(String email, String fullName, UserRole role) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("SecurePass123!"));
        user.setFullName(fullName);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        return new TestUser(saved, jwtService.generateAccessToken(saved));
    }

    private record TestUser(User user, String accessToken) {
    }
}
