package com.petcare.branch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.branch.repository.StoreBranchRepository;
import com.petcare.common.security.JwtService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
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
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class BranchIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_BRANCHES = "/api/v1/admin/branches";
    private static final String PUBLIC_BRANCHES = "/api/v1/branches";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StoreBranchRepository storeBranchRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM store_branches");
        if (!createdUserIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(createdUserIds.size(), "?"));
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
            createdUserIds.clear();
        }
    }

    @Test
    void adminBranchCrud_enforcesSingleHeadquartersAndPublicListsOnlyActiveBranches() throws Exception {
        TestUser admin = createTestUser("branch.admin", UserRole.ADMIN);
        TestUser customer = createTestUser("branch.cust", UserRole.CUSTOMER);
        TestUser sales = createTestUser("branch.sales", UserRole.SALES);

        // Non-admin RBAC checks
        mockMvc.perform(get(ADMIN_BRANCHES))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(ADMIN_BRANCHES).header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(ADMIN_BRANCHES)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Unauthorized",
                                "address", "123 Street",
                                "phone", "0901234567",
                                "latitude", 10.77,
                                "longitude", 106.70
                        ))))
                .andExpect(status().isForbidden());

        // Validation check (latitude out of range)
        mockMvc.perform(post(ADMIN_BRANCHES)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Bad Coords",
                                "address", "123 Street",
                                "phone", "0901234567",
                                "latitude", 95.0,
                                "longitude", 106.70
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // 1. Create first branch as Headquarters
        MvcResult create1 = mockMvc.perform(post(ADMIN_BRANCHES)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Mochi Pet Q1",
                                "isHeadquarters", true,
                                "address", "45 Nguyen Hue, Q1, TP.HCM",
                                "phone", "02811112222",
                                "latitude", 10.7756,
                                "longitude", 106.7019,
                                "isActive", true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Mochi Pet Q1"))
                .andExpect(jsonPath("$.data.isHeadquarters").value(true))
                .andExpect(jsonPath("$.data.isActive").value(true))
                .andReturn();
        long branch1Id = readData(create1).path("id").asLong();

        // 2. Create second branch ALSO with isHeadquarters=true -> branch 1 automatically demoted
        MvcResult create2 = mockMvc.perform(post(ADMIN_BRANCHES)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Mochi Pet Q7",
                                "isHeadquarters", true,
                                "address", "100 Nguyen Van Linh, Q7, TP.HCM",
                                "phone", "02833334444",
                                "latitude", 10.7295,
                                "longitude", 106.7218,
                                "isActive", true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.isHeadquarters").value(true))
                .andReturn();
        long branch2Id = readData(create2).path("id").asLong();

        assertThat(storeBranchRepository.findById(branch1Id).orElseThrow().isHeadquarters()).isFalse();
        assertThat(storeBranchRepository.findById(branch2Id).orElseThrow().isHeadquarters()).isTrue();

        // 3. Update branch 1 back to headquarters and deactivate branch 2
        mockMvc.perform(put(ADMIN_BRANCHES + "/" + branch1Id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Mochi Pet Q1 Flagship",
                                "isHeadquarters", true,
                                "address", "45 Nguyen Hue, Q1, TP.HCM",
                                "phone", "02811112222",
                                "latitude", 10.7756,
                                "longitude", 106.7019,
                                "isActive", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Mochi Pet Q1 Flagship"))
                .andExpect(jsonPath("$.data.isHeadquarters").value(true));

        assertThat(storeBranchRepository.findById(branch2Id).orElseThrow().isHeadquarters()).isFalse();

        mockMvc.perform(put(ADMIN_BRANCHES + "/" + branch2Id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Mochi Pet Q7",
                                "isHeadquarters", false,
                                "address", "100 Nguyen Van Linh, Q7, TP.HCM",
                                "phone", "02833334444",
                                "latitude", 10.7295,
                                "longitude", 106.7218,
                                "isActive", false
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isActive").value(false));

        // Admin GET lists both branches (HQ first)
        mockMvc.perform(get(ADMIN_BRANCHES)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(branch1Id))
                .andExpect(jsonPath("$.data[0].isHeadquarters").value(true));

        // Public GET is permitAll and returns only active branches
        mockMvc.perform(get(PUBLIC_BRANCHES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(branch1Id));

        // Delete branch 2
        mockMvc.perform(delete(ADMIN_BRANCHES + "/" + branch2Id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(storeBranchRepository.findById(branch2Id)).isEmpty();
    }

    private TestUser createTestUser(String prefix, UserRole role) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = new User();
        user.setEmail(prefix + "." + suffix + "@petcare.local");
        user.setPasswordHash(passwordEncoder.encode("Password@123"));
        user.setFullName("Test " + prefix);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        return new TestUser(saved, jwtService.generateAccessToken(saved));
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private static String bearer(TestUser user) {
        return "Bearer " + user.token();
    }

    private record TestUser(User user, String token) {
    }
}
