package com.petcare.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.auth.domain.RefreshToken;
import com.petcare.auth.repository.RefreshTokenRepository;
import com.petcare.auth.service.AuthEmailService;
import com.petcare.auth.service.LoginRateLimiter;
import com.petcare.common.security.TokenHashService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.Address;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.AddressRepository;
import com.petcare.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class UserIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private TokenHashService tokenHashService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private LoginRateLimiter loginRateLimiter;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private JavaMailSenderImpl javaMailSender;

    @MockitoSpyBean
    private AuthEmailService authEmailService;

    @BeforeEach
    void resetLimiter() {
        reset(javaMailSender, authEmailService);
        loginRateLimiter.clear();
    }

    @AfterEach
    void cleanUpTestData() {
        jdbcTemplate.update("DELETE FROM registration_otps");
        jdbcTemplate.update("DELETE FROM addresses");
        jdbcTemplate.update("DELETE FROM users WHERE LOWER(email) <> 'admin@petcare.local'");
    }

    @Test
    void profile_getAndUpdate_persistsInPostgres() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        AuthTokens customer = registerCustomer("profile.user@petcare.local", "Mochi Owner", "0901112233");

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("profile.user@petcare.local"))
                .andExpect(jsonPath("$.data.fullName").value("Mochi Owner"))
                .andExpect(jsonPath("$.data.phone").value("0901112233"))
                .andExpect(jsonPath("$.data.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());

        mockMvc.perform(put("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Mochi Updated",
                                "phone", "0988776655"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fullName").value("Mochi Updated"))
                .andExpect(jsonPath("$.data.phone").value("0988776655"));

        mockMvc.perform(put("/api/v1/users/me/avatar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "avatarUrl", "ftp://invalid.local/avatar.png"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(put("/api/v1/users/me/avatar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "avatarUrl", "https://cdn.petcare.local/avatars/mochi.png"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.avatarUrl").value("https://cdn.petcare.local/avatars/mochi.png"));

        User persisted = userRepository.findByEmailIgnoreCase("profile.user@petcare.local").orElseThrow();
        assertThat(persisted.getFullName()).isEqualTo("Mochi Updated");
        assertThat(persisted.getPhone()).isEqualTo("0988776655");
        assertThat(persisted.getAvatarUrl()).isEqualTo("https://cdn.petcare.local/avatars/mochi.png");

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Mochi Updated"))
                .andExpect(jsonPath("$.data.avatarUrl").value("https://cdn.petcare.local/avatars/mochi.png"));
    }

    @Test
    void addresses_settingDefaultClearsPreviousDefault_andRejectsOtherUsersAddressWith404() throws Exception {
        AuthTokens customerA = registerCustomer("addr.a@petcare.local", "Customer A", "0901000001");
        AuthTokens customerB = registerCustomer("addr.b@petcare.local", "Customer B", "0901000002");

        Long addr1Id = createAddress(customerA.accessToken(), "Home", "0901000001", "123 Le Loi", true);
        Long addr2Id = createAddress(customerA.accessToken(), "Office", "0901000001", "456 Nguyen Hue", true);
        Long addr3Id = createAddress(customerA.accessToken(), "Parents", "0901000001", "789 Vo Van Tan", false);

        List<Address> afterCreates = addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(customerA.userId());
        assertThat(afterCreates).hasSize(3);
        assertThat(afterCreates.stream().filter(Address::isDefault).map(Address::getId))
                .containsExactly(addr2Id);
        assertThat(addressRepository.findById(addr1Id).orElseThrow().isDefault()).isFalse();
        assertThat(addressRepository.findById(addr2Id).orElseThrow().isDefault()).isTrue();
        assertThat(addressRepository.findById(addr3Id).orElseThrow().isDefault()).isFalse();

        mockMvc.perform(put("/api/v1/users/me/addresses/" + addr3Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Parents Updated",
                                "phone", "0909998888",
                                "province", "Ho Chi Minh",
                                "district", "District 3",
                                "ward", "Ward 6",
                                "street", "789 Vo Van Tan",
                                "isDefault", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.receiverName").value("Parents Updated"))
                .andExpect(jsonPath("$.data.isDefault").value(true));

        assertThat(addressRepository.findById(addr2Id).orElseThrow().isDefault()).isFalse();
        assertThat(addressRepository.findById(addr3Id).orElseThrow().isDefault()).isTrue();

        mockMvc.perform(get("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(addr3Id))
                .andExpect(jsonPath("$.data[0].isDefault").value(true));

        mockMvc.perform(put("/api/v1/users/me/addresses/" + addr3Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Intruder",
                                "phone", "0909998888",
                                "province", "Ho Chi Minh",
                                "district", "District 1",
                                "ward", "Ben Nghe",
                                "street", "1 Dong Khoi",
                                "isDefault", false
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(delete("/api/v1/users/me/addresses/" + addr3Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerB.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(delete("/api/v1/users/me/addresses/" + addr1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(addressRepository.findById(addr1Id)).isEmpty();

        createUserDirectly("sales.noaddr@petcare.local", "SalesPass123!", "Sales Staff", UserRole.SALES);
        AuthTokens salesTokens = login("sales.noaddr@petcare.local", "SalesPass123!");

        mockMvc.perform(get("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesTokens.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void addresses_saveUpdateAndValidateOptionalCoordinates() throws Exception {
        AuthTokens customer = registerCustomer("addr.coords@petcare.local", "Coord Owner", "0901223344");

        MvcResult createResult = mockMvc.perform(post("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Coord Owner",
                                "phone", "0901223344",
                                "province", "Ho Chi Minh",
                                "district", "District 1",
                                "ward", "Ben Nghe",
                                "street", "45 Nguyen Hue",
                                "isDefault", true,
                                "latitude", 10.7756,
                                "longitude", 106.7019
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.latitude").value(10.7756))
                .andExpect(jsonPath("$.data.longitude").value(106.7019))
                .andReturn();
        long addressId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/users/me/addresses/" + addressId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Coord Owner",
                                "phone", "0901223344",
                                "province", "Ho Chi Minh",
                                "district", "District 7",
                                "ward", "Tan Phu",
                                "street", "100 Nguyen Van Linh",
                                "isDefault", true,
                                "latitude", 10.7295,
                                "longitude", 106.7218
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.latitude").value(10.7295))
                .andExpect(jsonPath("$.data.longitude").value(106.7218));

        mockMvc.perform(post("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Bad Coord",
                                "phone", "0901223344",
                                "province", "Ho Chi Minh",
                                "district", "District 1",
                                "ward", "Ben Nghe",
                                "street", "1 Le Loi",
                                "latitude", 91.0,
                                "longitude", 106.7
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void adminUsers_nonAdminRolesReturn403JsonEnvelope() throws Exception {
        AuthTokens customer = registerCustomer("rbac.customer@petcare.local", "Customer", "0901000010");
        createUserDirectly("rbac.sales@petcare.local", "StaffPass123!", "Sales", UserRole.SALES);
        AuthTokens sales = login("rbac.sales@petcare.local", "StaffPass123!");
        createUserDirectly("rbac.groomer@petcare.local", "StaffPass123!", "Groomer", UserRole.GROOMER);
        AuthTokens groomer = login("rbac.groomer@petcare.local", "StaffPass123!");

        for (AuthTokens nonAdmin : List.of(customer, sales, groomer)) {
            mockMvc.perform(get("/api/v1/admin/users")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonAdmin.accessToken()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(post("/api/v1/admin/users")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonAdmin.accessToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", "blocked.create@petcare.local",
                                    "password", "StaffPass123!",
                                    "fullName", "Blocked",
                                    "role", "SALES"
                            ))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(put("/api/v1/admin/users/" + customer.userId() + "/role")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonAdmin.accessToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("role", "ADMIN"))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(put("/api/v1/admin/users/" + customer.userId() + "/status")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonAdmin.accessToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", "LOCKED"))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        }
    }

    @Test
    void adminUsers_createStaffAndLockAccount_revokesRefreshTokensWhenLocked() throws Exception {
        AuthTokens admin = login("admin@petcare.local", "Admin@123456");

        MvcResult createResult = mockMvc.perform(post("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "New.Staff@PetCare.local",
                                "password", "StaffPass123!",
                                "fullName", "New Sales Staff",
                                "phone", "0907778889",
                                "role", "SALES"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("new.staff@petcare.local"))
                .andExpect(jsonPath("$.data.role").value("SALES"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andReturn();

        Long staffId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        User createdStaff = userRepository.findById(staffId).orElseThrow();
        assertThat(createdStaff.getPasswordHash()).matches("^\\$2[ab]\\$12\\$.*");
        assertThat(passwordEncoder.matches("StaffPass123!", createdStaff.getPasswordHash())).isTrue();

        mockMvc.perform(post("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "NEW.STAFF@petcare.local",
                                "password", "StaffPass123!",
                                "fullName", "Duplicate Staff",
                                "role", "SALES"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("EMAIL_EXISTS"));

        AuthTokens staffTokens = login("new.staff@petcare.local", "StaffPass123!");
        RefreshToken storedRefresh = refreshTokenRepository
                .findByTokenHash(tokenHashService.sha256Hex(staffTokens.refreshToken()))
                .orElseThrow();
        assertThat(storedRefresh.isRevoked()).isFalse();

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("role", "SALES")
                        .param("status", "ACTIVE")
                        .param("page", "0")
                        .param("size", "10")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.meta.page").value(0))
                .andExpect(jsonPath("$.meta.size").value(10))
                .andExpect(jsonPath("$.meta.total").value(1))
                .andExpect(jsonPath("$.data[0].id").value(staffId))
                .andExpect(jsonPath("$.data[0].email").value("new.staff@petcare.local"));

        mockMvc.perform(put("/api/v1/admin/users/" + staffId + "/role")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "GROOMER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("GROOMER"));

        assertThat(userRepository.findById(staffId).orElseThrow().getRole()).isEqualTo(UserRole.GROOMER);

        mockMvc.perform(put("/api/v1/admin/users/" + staffId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "LOCKED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("LOCKED"));

        assertThat(userRepository.findById(staffId).orElseThrow().getStatus()).isEqualTo(UserStatus.LOCKED);
        RefreshToken afterLockRefresh = refreshTokenRepository
                .findByTokenHash(tokenHashService.sha256Hex(staffTokens.refreshToken()))
                .orElseThrow();
        assertThat(afterLockRefresh.isRevoked()).isTrue();

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffTokens.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_LOCKED"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", staffTokens.refreshToken()))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("TOKEN_INVALID"));

        mockMvc.perform(put("/api/v1/admin/users/" + admin.userId() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "LOCKED"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(put("/api/v1/admin/users/" + admin.userId() + "/role")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "CUSTOMER"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(put("/api/v1/admin/users/" + staffId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACTIVE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @Test
    void adminUsers_rejectsDisallowedSortFields_andClampsPaginationBounds() throws Exception {
        AuthTokens admin = login("admin@petcare.local", "Admin@123456");

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("sort", "passwordHash,asc")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("sort", "nonExistent,desc")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("sort", "email,asc")
                        .param("page", "-2")
                        .param("size", "250")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.meta.page").value(0))
                .andExpect(jsonPath("$.meta.size").value(100));
    }

    @Test
    void addresses_concurrentDefaultUpdates_preserveSingleDefaultAddress() throws Exception {
        AuthTokens customer = registerCustomer("conc.addr@petcare.local", "Concurrent Owner", "0901234000");

        int threadCount = 4;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger counter = new AtomicInteger(0);
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < threadCount; i++) {
                Callable<Integer> task = () -> {
                    int idx = counter.incrementAndGet();
                    ready.countDown();
                    assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
                    return mockMvc.perform(post("/api/v1/users/me/addresses")
                                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(Map.of(
                                            "receiverName", "Concurrent " + idx,
                                            "phone", "090123400" + idx,
                                            "province", "Ho Chi Minh",
                                            "district", "District 1",
                                            "ward", "Ben Nghe",
                                            "street", idx + " Nguyen Hue",
                                            "isDefault", true
                                    ))))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                };
                futures.add(executor.submit(task));
            }

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            for (Future<Integer> future : futures) {
                assertThat(future.get(10, TimeUnit.SECONDS)).isEqualTo(201);
            }
        } finally {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }

        List<Address> saved = addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(customer.userId());
        assertThat(saved).hasSize(threadCount);
        assertThat(saved.stream().filter(Address::isDefault).count()).isEqualTo(1);
    }

    private AuthTokens registerCustomer(String email, String fullName, String phone) throws Exception {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "SecurePass123!",
                                "fullName", fullName,
                                "phone", phone
                        ))))
                .andExpect(status().isAccepted());

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(authEmailService, timeout(3000)).sendRegistrationOtpEmail(
                eq(normalizedEmail),
                eq(fullName),
                otpCaptor.capture(),
                eq(10L)
        );

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", normalizedEmail,
                                "otp", otpCaptor.getValue()
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        return extractTokens(result);
    }

    private AuthTokens login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        return extractTokens(result);
    }

    private Long createAddress(
            String accessToken,
            String receiverName,
            String phone,
            String street,
            boolean isDefault
    ) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", receiverName,
                                "phone", phone,
                                "province", "Ho Chi Minh",
                                "district", "District 1",
                                "ward", "Ben Nghe",
                                "street", street,
                                "isDefault", isDefault
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asLong();
    }

    private void createUserDirectly(String email, String rawPassword, String fullName, UserRole role) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setFullName(fullName);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
    }

    private AuthTokens extractTokens(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode data = root.get("data");
        return new AuthTokens(
                data.get("user").get("id").asLong(),
                data.get("accessToken").asText(),
                data.get("refreshToken").asText()
        );
    }

    private record AuthTokens(Long userId, String accessToken, String refreshToken) {
    }
}
