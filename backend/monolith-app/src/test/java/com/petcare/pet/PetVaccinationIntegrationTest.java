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
import com.petcare.pet.domain.PetVaccination;
import com.petcare.pet.domain.VaccinationSource;
import com.petcare.pet.domain.VaccinationType;
import com.petcare.pet.repository.PetVaccinationRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.time.LocalDate;
import java.time.ZoneId;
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
class PetVaccinationIntegrationTest extends AbstractIntegrationTest {

    private static final String PETS_ENDPOINT = "/api/v1/pets";
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PetVaccinationRepository petVaccinationRepository;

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
        jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
        createdUserIds.clear();
    }

    @Test
    void createVaccination_autoCalculatesNextDueAt_whenOmitted() throws Exception {
        TestUser customer = createTestUser("vacc.crud@petcare.local", "Vacc Owner", UserRole.CUSTOMER);
        Long petId = createPetForCustomer(customer.accessToken(), "Mochi", "DOG");

        mockMvc.perform(get(vaccinationsUrl(petId)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        Map<String, Object> vaccinePayload = new LinkedHashMap<>();
        vaccinePayload.put("vaccineName", "  Rabies  ");
        vaccinePayload.put("type", "VACCINE");
        vaccinePayload.put("vaccinatedAt", "2026-01-15");
        vaccinePayload.put("imageUrl", "   ");
        vaccinePayload.put("note", "  Annual shot  ");

        MvcResult vaccineResult = mockMvc.perform(post(vaccinationsUrl(petId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vaccinePayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.petId").value(petId))
                .andExpect(jsonPath("$.data.vaccineName").value("Rabies"))
                .andExpect(jsonPath("$.data.type").value("VACCINE"))
                .andExpect(jsonPath("$.data.vaccinatedAt").value("2026-01-15"))
                .andExpect(jsonPath("$.data.nextDueAt").value("2027-01-15"))
                .andExpect(jsonPath("$.data.imageUrl").isEmpty())
                .andExpect(jsonPath("$.data.source").value("MANUAL"))
                .andExpect(jsonPath("$.data.note").value("Annual shot"))
                .andReturn();

        Long vaccineId = readDataId(vaccineResult);

        Map<String, Object> dewormingPayload = new LinkedHashMap<>();
        dewormingPayload.put("vaccineName", "Drontal Plus");
        dewormingPayload.put("type", "DEWORMING");
        dewormingPayload.put("vaccinatedAt", "2026-01-15");
        dewormingPayload.put("imageUrl", "https://res.cloudinary.com/demo/image/upload/v1/deworming.jpg");
        dewormingPayload.put("source", "OCR");

        MvcResult dewormingResult = mockMvc.perform(post(vaccinationsUrl(petId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dewormingPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.type").value("DEWORMING"))
                .andExpect(jsonPath("$.data.vaccinatedAt").value("2026-01-15"))
                .andExpect(jsonPath("$.data.nextDueAt").value("2026-04-15"))
                .andExpect(jsonPath("$.data.source").value("OCR"))
                .andExpect(jsonPath("$.data.imageUrl")
                        .value("https://res.cloudinary.com/demo/image/upload/v1/deworming.jpg"))
                .andReturn();

        Long dewormingId = readDataId(dewormingResult);

        // List returns records ordered by vaccinatedAt DESC, id DESC
        mockMvc.perform(get(vaccinationsUrl(petId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(dewormingId))
                .andExpect(jsonPath("$.data[1].id").value(vaccineId));

        // Update with explicit nextDueAt
        Map<String, Object> updatePayload = new LinkedHashMap<>();
        updatePayload.put("vaccineName", "Rabies Booster");
        updatePayload.put("type", "VACCINE");
        updatePayload.put("vaccinatedAt", "2026-02-01");
        updatePayload.put("nextDueAt", "2026-08-01");
        updatePayload.put("source", "MANUAL");
        updatePayload.put("note", "Updated booster");

        mockMvc.perform(put(vaccinationsUrl(petId) + "/" + vaccineId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.vaccineName").value("Rabies Booster"))
                .andExpect(jsonPath("$.data.vaccinatedAt").value("2026-02-01"))
                .andExpect(jsonPath("$.data.nextDueAt").value("2026-08-01"))
                .andExpect(jsonPath("$.data.note").value("Updated booster"));

        PetVaccination updated = petVaccinationRepository.findById(vaccineId).orElseThrow();
        assertThat(updated.getVaccineName()).isEqualTo("Rabies Booster");
        assertThat(updated.getType()).isEqualTo(VaccinationType.VACCINE);
        assertThat(updated.getNextDueAt()).isEqualTo(LocalDate.of(2026, 8, 1));
        assertThat(updated.getSource()).isEqualTo(VaccinationSource.MANUAL);

        // Update with omitted nextDueAt auto-calculates based on updated type/date
        Map<String, Object> updateAutoDuePayload = Map.of(
                "vaccineName", "Drontal Updated",
                "type", "DEWORMING",
                "vaccinatedAt", "2026-03-10"
        );
        mockMvc.perform(put(vaccinationsUrl(petId) + "/" + dewormingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateAutoDuePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nextDueAt").value("2026-06-10"))
                .andExpect(jsonPath("$.data.source").value("MANUAL"));

        // Delete vaccination record
        mockMvc.perform(delete(vaccinationsUrl(petId) + "/" + dewormingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(petVaccinationRepository.findById(dewormingId)).isEmpty();

        mockMvc.perform(get(vaccinationsUrl(petId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(vaccineId));
    }

    @Test
    void createOrUpdateVaccination_rejectsNextDueBeforeVaccinatedAt_with400() throws Exception {
        TestUser customer = createTestUser("vacc.validation@petcare.local", "Validator", UserRole.CUSTOMER);
        Long petId = createPetForCustomer(customer.accessToken(), "Luna", "CAT");

        Map<String, Object> invalidCreate = Map.of(
                "vaccineName", "3-in-1",
                "type", "VACCINE",
                "vaccinatedAt", "2026-05-10",
                "nextDueAt", "2026-05-09"
        );

        mockMvc.perform(post(vaccinationsUrl(petId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidCreate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Invalid imageUrl and blank vaccineName rejected
        for (Map<String, Object> payload : List.<Map<String, Object>>of(
                Map.of("vaccineName", "  ", "type", "VACCINE", "vaccinatedAt", "2026-05-10"),
                Map.of("vaccineName", "Rabies", "type", "VACCINE", "vaccinatedAt", "2026-05-10",
                        "imageUrl", "ftp://invalid.local/cert.jpg"),
                Map.of("vaccineName", "Rabies", "type", "VACCINE", "vaccinatedAt", "2026-05-10",
                        "imageUrl", "not a url")
        )) {
            mockMvc.perform(post(vaccinationsUrl(petId))
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(payload)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }

        // Valid boundary: nextDueAt == vaccinatedAt succeeds
        MvcResult validResult = mockMvc.perform(post(vaccinationsUrl(petId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vaccineName", "Same Day Check",
                                "type", "VACCINE",
                                "vaccinatedAt", "2026-05-10",
                                "nextDueAt", "2026-05-10"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.nextDueAt").value("2026-05-10"))
                .andReturn();

        Long vaccinationId = readDataId(validResult);

        // Update with nextDueAt < vaccinatedAt rejected with 400
        mockMvc.perform(put(vaccinationsUrl(petId) + "/" + vaccinationId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vaccineName", "Same Day Check",
                                "type", "VACCINE",
                                "vaccinatedAt", "2026-05-10",
                                "nextDueAt", "2026-05-01"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void crossOwner_cannotAccessOrModifyOtherUsersPetVaccinations_returns404() throws Exception {
        TestUser ownerA = createTestUser("vacc.owner.a@petcare.local", "Owner A", UserRole.CUSTOMER);
        TestUser ownerB = createTestUser("vacc.owner.b@petcare.local", "Owner B", UserRole.CUSTOMER);
        TestUser admin = createTestUser("vacc.admin@petcare.local", "Admin", UserRole.ADMIN);
        TestUser sales = createTestUser("vacc.sales@petcare.local", "Sales", UserRole.SALES);
        TestUser groomer = createTestUser("vacc.groomer@petcare.local", "Groomer", UserRole.GROOMER);

        Long petA1 = createPetForCustomer(ownerA.accessToken(), "Milo", "DOG");
        Long petA2 = createPetForCustomer(ownerA.accessToken(), "Bông", "CAT");
        Long deletedPetA = createPetForCustomer(ownerA.accessToken(), "Old Pet", "DOG");

        MvcResult createdVacc = mockMvc.perform(post(vaccinationsUrl(petA1))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vaccineName", "5-in-1",
                                "type", "VACCINE",
                                "vaccinatedAt", "2026-03-01"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        Long vaccId = readDataId(createdVacc);

        mockMvc.perform(delete(PETS_ENDPOINT + "/" + deletedPetA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken()))
                .andExpect(status().isOk());

        // Cross-owner must receive 404 on all 5 endpoints
        mockMvc.perform(get(vaccinationsUrl(petA1))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerB.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(post(vaccinationsUrl(petA1))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vaccineName", "Hijack",
                                "type", "VACCINE",
                                "vaccinatedAt", "2026-03-01"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(put(vaccinationsUrl(petA1) + "/" + vaccId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vaccineName", "Hijack",
                                "type", "VACCINE",
                                "vaccinatedAt", "2026-03-01"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(delete(vaccinationsUrl(petA1) + "/" + vaccId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerB.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(get(remindersUrl(petA1))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerB.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Mismatched petId + vaccinationId belonging to another pet of the same owner -> 404
        mockMvc.perform(put(vaccinationsUrl(petA2) + "/" + vaccId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vaccineName", "Wrong Pet",
                                "type", "VACCINE",
                                "vaccinatedAt", "2026-03-01"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(delete(vaccinationsUrl(petA2) + "/" + vaccId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Soft-deleted pet -> 404 even for owner
        mockMvc.perform(get(vaccinationsUrl(deletedPetA))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(get(remindersUrl(deletedPetA))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerA.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Non-CUSTOMER roles -> 403 FORBIDDEN on all 5 endpoints
        for (TestUser nonCustomer : List.of(admin, sales, groomer)) {
            mockMvc.perform(get(vaccinationsUrl(petA1))
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonCustomer.accessToken()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(post(vaccinationsUrl(petA1))
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonCustomer.accessToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "vaccineName", "Staff Shot",
                                    "type", "VACCINE",
                                    "vaccinatedAt", "2026-03-01"
                            ))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(put(vaccinationsUrl(petA1) + "/" + vaccId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonCustomer.accessToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "vaccineName", "Staff Shot",
                                    "type", "VACCINE",
                                    "vaccinatedAt", "2026-03-01"
                            ))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(delete(vaccinationsUrl(petA1) + "/" + vaccId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonCustomer.accessToken()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(get(remindersUrl(petA1))
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonCustomer.accessToken()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        }
    }

    @Test
    void remindersEndpoint_returnsUpcomingDueDatesOrderedByNextDueAt() throws Exception {
        TestUser customer = createTestUser("vacc.reminders@petcare.local", "Reminder Owner", UserRole.CUSTOMER);
        Long petId = createPetForCustomer(customer.accessToken(), "Cacao", "DOG");

        LocalDate today = LocalDate.now(VN_ZONE);
        LocalDate vaccinatedAt = today.minusMonths(6);

        Long upcomingId = createVaccination(customer.accessToken(), petId, "Rabies", "VACCINE",
                vaccinatedAt, today.plusDays(8));
        Long overdueId = createVaccination(customer.accessToken(), petId, "Deworming Old", "DEWORMING",
                vaccinatedAt, today.minusDays(2));
        Long dueBoundaryId = createVaccination(customer.accessToken(), petId, "7-in-1", "VACCINE",
                vaccinatedAt, today.plusDays(7));
        Long dueTodayFirstId = createVaccination(customer.accessToken(), petId, "Deworming Today A", "DEWORMING",
                vaccinatedAt, today);
        Long dueTodaySecondId = createVaccination(customer.accessToken(), petId, "Deworming Today B", "DEWORMING",
                vaccinatedAt, today);

        // Insert a record with NULL next_due_at directly to confirm reminders filters it out
        jdbcTemplate.update(
                """
                INSERT INTO pet_vaccinations (pet_id, vaccine_name, type, vaccinated_at, next_due_at, source)
                VALUES (?, ?, ?, ?, NULL, 'MANUAL')
                """,
                petId, "No Due Date", "VACCINE", vaccinatedAt
        );

        mockMvc.perform(get(remindersUrl(petId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(5))
                .andExpect(jsonPath("$.data[0].vaccinationId").value(overdueId))
                .andExpect(jsonPath("$.data[0].vaccineName").value("Deworming Old"))
                .andExpect(jsonPath("$.data[0].type").value("DEWORMING"))
                .andExpect(jsonPath("$.data[0].nextDueAt").value(today.minusDays(2).toString()))
                .andExpect(jsonPath("$.data[0].daysRemaining").value(-2))
                .andExpect(jsonPath("$.data[0].status").value("OVERDUE"))
                .andExpect(jsonPath("$.data[1].vaccinationId").value(dueTodayFirstId))
                .andExpect(jsonPath("$.data[1].daysRemaining").value(0))
                .andExpect(jsonPath("$.data[1].status").value("DUE_SOON"))
                .andExpect(jsonPath("$.data[2].vaccinationId").value(dueTodaySecondId))
                .andExpect(jsonPath("$.data[2].daysRemaining").value(0))
                .andExpect(jsonPath("$.data[2].status").value("DUE_SOON"))
                .andExpect(jsonPath("$.data[3].vaccinationId").value(dueBoundaryId))
                .andExpect(jsonPath("$.data[3].daysRemaining").value(7))
                .andExpect(jsonPath("$.data[3].status").value("DUE_SOON"))
                .andExpect(jsonPath("$.data[4].vaccinationId").value(upcomingId))
                .andExpect(jsonPath("$.data[4].vaccineName").value("Rabies"))
                .andExpect(jsonPath("$.data[4].type").value("VACCINE"))
                .andExpect(jsonPath("$.data[4].nextDueAt").value(today.plusDays(8).toString()))
                .andExpect(jsonPath("$.data[4].daysRemaining").value(8))
                .andExpect(jsonPath("$.data[4].status").value("UPCOMING"));
    }

    private Long createVaccination(
            String accessToken,
            Long petId,
            String vaccineName,
            String type,
            LocalDate vaccinatedAt,
            LocalDate nextDueAt
    ) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("vaccineName", vaccineName);
        payload.put("type", type);
        payload.put("vaccinatedAt", vaccinatedAt.toString());
        payload.put("nextDueAt", nextDueAt.toString());

        MvcResult result = mockMvc.perform(post(vaccinationsUrl(petId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andReturn();
        return readDataId(result);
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

    private String vaccinationsUrl(Long petId) {
        return PETS_ENDPOINT + "/" + petId + "/vaccinations";
    }

    private String remindersUrl(Long petId) {
        return PETS_ENDPOINT + "/" + petId + "/reminders";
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
