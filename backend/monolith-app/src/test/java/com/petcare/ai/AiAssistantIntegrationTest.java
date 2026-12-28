package com.petcare.ai;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.security.JwtService;
import com.petcare.pet.domain.Pet;
import com.petcare.common.domain.PetSpecies;
import com.petcare.pet.repository.PetRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class AiAssistantIntegrationTest extends AbstractIntegrationTest {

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

    private final List<Long> createdPetIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        if (!createdPetIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(createdPetIds.size(), "?"));
            jdbcTemplate.update("DELETE FROM pets WHERE id IN (" + placeholders + ")", createdPetIds.toArray());
            createdPetIds.clear();
        }
        if (!createdUserIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(createdUserIds.size(), "?"));
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
            createdUserIds.clear();
        }
    }

    @Test
    void publicAiStatusAndChat_workWithoutAuthAndReturnGroundedStoreData() throws Exception {
        mockMvc.perform(get("/api/v1/ai/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.geminiConfigured").value(false));

        mockMvc.perform(post("/api/v1/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "message", "Bảng giá dịch vụ Spa hôm nay?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.mode").value("FALLBACK"))
                .andExpect(jsonPath("$.data.reply").isNotEmpty())
                .andExpect(jsonPath("$.data.suggestedLinks", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(post("/api/v1/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "message", "Hôm nay ngày bao nhiêu thế?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reply").value(org.hamcrest.Matchers.containsString("Hôm nay là")))
                .andExpect(jsonPath("$.data.suggestedProducts", hasSize(0)));

        mockMvc.perform(post("/api/v1/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "message", "Hôm nay có groomer nào có lịch trống không?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reply").isNotEmpty())
                .andExpect(jsonPath("$.data.suggestedProducts", hasSize(0)))
                .andExpect(jsonPath("$.data.suggestedLinks", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void authenticatedCustomerChat_validatesBlankPromptAndPersonalizesPetContext() throws Exception {
        User customer = new User();
        customer.setEmail("ai.cust." + UUID.randomUUID().toString().substring(0, 8) + "@petcare.local");
        customer.setPasswordHash(passwordEncoder.encode("Password@123"));
        customer.setFullName("AI Customer");
        customer.setRole(UserRole.CUSTOMER);
        customer.setStatus(UserStatus.ACTIVE);
        User savedUser = userRepository.saveAndFlush(customer);
        createdUserIds.add(savedUser.getId());

        Pet pet = new Pet();
        pet.setOwner(savedUser);
        pet.setName("Bông");
        pet.setSpecies(PetSpecies.DOG);
        pet.setBreed("Poodle");
        pet.setWeightKg(new BigDecimal("4.2"));
        pet.setAllergenTags(List.of("chicken"));
        Pet savedPet = petRepository.saveAndFlush(pet);
        createdPetIds.add(savedPet.getId());

        String token = jwtService.generateAccessToken(savedUser);

        mockMvc.perform(post("/api/v1/ai/chat")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "   "))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/ai/chat")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "message", "Gợi ý sữa tắm hoặc đồ ăn cho bé Bông tránh dị ứng",
                                "history", List.of(Map.of("role", "user", "content", "Xin chào"))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reply").isNotEmpty())
                .andExpect(jsonPath("$.data.suggestedLinks", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data.suggestedProducts", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data.suggestedProducts[0].averageRating").value(5.0));
    }
}
