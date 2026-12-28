package com.petcare.voucher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.security.JwtService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import com.petcare.voucher.domain.Voucher;
import com.petcare.voucher.domain.VoucherDiscountType;
import com.petcare.voucher.domain.VoucherScope;
import com.petcare.voucher.repository.VoucherRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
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
class VoucherIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_VOUCHERS = "/api/v1/admin/vouchers";
    private static final String PUBLIC_VOUCHERS = "/api/v1/vouchers";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VoucherRepository voucherRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM vouchers");
        if (!createdUserIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(createdUserIds.size(), "?"));
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
            createdUserIds.clear();
        }
    }

    @Test
    void adminVoucherCrudAndPublicAvailablePreview_enforceRulesAndCalculateDiscounts() throws Exception {
        TestUser admin = createTestUser("voucher.admin", UserRole.ADMIN);
        TestUser customer = createTestUser("voucher.cust", UserRole.CUSTOMER);
        TestUser sales = createTestUser("voucher.sales", UserRole.SALES);

        Instant now = Instant.now();
        Instant startsAt = now.minus(1, ChronoUnit.HOURS);
        Instant endsAt = now.plus(7, ChronoUnit.DAYS);

        // Non-admin RBAC checks
        mockMvc.perform(get(ADMIN_VOUCHERS).header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(ADMIN_VOUCHERS).header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isForbidden());

        // Reject PERCENT > 100
        mockMvc.perform(post(ADMIN_VOUCHERS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(voucherPayload(
                                "badpct", "Bad Percent", "PERCENT", 120L, 50_000L, 0L, 5, startsAt, endsAt, true
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Reject endsAt <= startsAt
        mockMvc.perform(post(ADMIN_VOUCHERS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(voucherPayload(
                                "baddate", "Bad Date", "FIXED", 20_000L, null, 0L, 5, endsAt, startsAt, true
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Create PERCENT voucher with lowercase + spaces -> normalized uppercase trimmed
        MvcResult percentResult = mockMvc.perform(post(ADMIN_VOUCHERS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(voucherPayload(
                                " mochi20 ", "Giảm 20% tối đa 50k", "PERCENT", 20L, 50_000L, 200_000L, 10, startsAt, endsAt, true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("MOCHI20"))
                .andExpect(jsonPath("$.data.remainingCount").value(10))
                .andReturn();
        long percentId = readData(percentResult).path("id").asLong();

        // Duplicate code (case-insensitive) -> 409 CONFLICT
        mockMvc.perform(post(ADMIN_VOUCHERS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(voucherPayload(
                                "mochi20", "Duplicate", "FIXED", 10_000L, null, 0L, 5, startsAt, endsAt, true
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Create FIXED voucher + expired + exhausted vouchers to test /available filter
        mockMvc.perform(post(ADMIN_VOUCHERS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(voucherPayload(
                                "FLAT30K", "Giảm 30k", "FIXED", 30_000L, null, 100_000L, 5, startsAt, endsAt, true
                        ))))
                .andExpect(status().isCreated());

        // Expired voucher (should not appear in /available)
        mockMvc.perform(post(ADMIN_VOUCHERS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(voucherPayload(
                                "EXPIRED1", "Expired", "FIXED", 15_000L, null, 0L, 5,
                                now.minus(10, ChronoUnit.DAYS), now.minus(1, ChronoUnit.DAYS), true
                        ))))
                .andExpect(status().isCreated());

        // Exhausted voucher inserted with usedCount == usageLimit
        Voucher exhausted = new Voucher();
        exhausted.setCode("SOLDOUT");
        exhausted.setName("Sold Out");
        exhausted.setDiscountType(VoucherDiscountType.FIXED);
        exhausted.setDiscountValue(25_000L);
        exhausted.setMinOrderAmount(0L);
        exhausted.setUsageLimit(2);
        exhausted.setUsedCount(2);
        exhausted.setStartsAt(startsAt);
        exhausted.setEndsAt(endsAt);
        exhausted.setActive(true);
        exhausted = voucherRepository.saveAndFlush(exhausted);

        // Update exhausted voucher with usageLimit < usedCount -> 400 VALIDATION_ERROR
        mockMvc.perform(put(ADMIN_VOUCHERS + "/" + exhausted.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(voucherPayload(
                                "SOLDOUT", "Sold Out", "FIXED", 25_000L, null, 0L, 1, startsAt, endsAt, true
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Public GET /available (permitAll) returns only MOCHI20 and FLAT30K
        mockMvc.perform(get(PUBLIC_VOUCHERS + "/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        // Toggle status of FLAT30K to inactive -> /available returns only MOCHI20
        long flatId = voucherRepository.findByCodeIgnoreCase("FLAT30K").orElseThrow().getId();
        mockMvc.perform(put(ADMIN_VOUCHERS + "/" + flatId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("isActive", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isActive").value(false));

        mockMvc.perform(get(PUBLIC_VOUCHERS + "/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value("MOCHI20"));

        // Preview PERCENT with cap (20% of 400k = 80k -> capped at 50k)
        mockMvc.perform(post(PUBLIC_VOUCHERS + "/preview")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "mochi20",
                                "subtotal", 400_000L
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("MOCHI20"))
                .andExpect(jsonPath("$.data.discountAmount").value(50_000L))
                .andExpect(jsonPath("$.data.remainingCount").value(10));

        // Preview below minOrderAmount (200k) -> 400 VALIDATION_ERROR
        mockMvc.perform(post(PUBLIC_VOUCHERS + "/preview")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "MOCHI20",
                                "subtotal", 150_000L
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Preview exhausted -> 409 CONFLICT
        mockMvc.perform(post(PUBLIC_VOUCHERS + "/preview")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "SOLDOUT",
                                "subtotal", 300_000L
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Update MOCHI20 usageLimit >= usedCount succeeds
        mockMvc.perform(put(ADMIN_VOUCHERS + "/" + percentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(voucherPayload(
                                "MOCHI20", "Giảm 20% VIP", "PERCENT", 20L, 60_000L, 200_000L, 15, startsAt, endsAt, true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.usageLimit").value(15))
                .andExpect(jsonPath("$.data.remainingCount").value(15));
    }

    @Test
    void shippingVouchers_supportFreeShipFixedPercentWithMinOrderAndRejectOrderFreeShip() throws Exception {
        TestUser admin = createTestUser("shipv.admin", UserRole.ADMIN);
        TestUser customer = createTestUser("shipv.cust", UserRole.CUSTOMER);

        Instant now = Instant.now();
        Instant startsAt = now.minus(1, ChronoUnit.HOURS);
        Instant endsAt = now.plus(7, ChronoUnit.DAYS);

        // ORDER scope cannot use FREE_SHIP -> 400 VALIDATION_ERROR
        Map<String, Object> badOrderFreeShip = voucherPayload(
                "BADORDERFREE", "Bad Free Ship", "FREE_SHIP", 0L, null, 100_000L, 10, startsAt, endsAt, true
        );
        badOrderFreeShip.put("voucherScope", "ORDER");
        mockMvc.perform(post(ADMIN_VOUCHERS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badOrderFreeShip)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // SHIPPING FREE_SHIP with minOrderAmount = 200k
        Map<String, Object> freeShip = voucherPayload(
                "FREESHIP200", "Miễn phí vận chuyển đơn từ 200k", "FREE_SHIP", 0L, null, 200_000L, 10, startsAt, endsAt, true
        );
        freeShip.put("voucherScope", "SHIPPING");
        mockMvc.perform(post(ADMIN_VOUCHERS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(freeShip)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.voucherScope").value("SHIPPING"))
                .andExpect(jsonPath("$.data.discountType").value("FREE_SHIP"))
                .andExpect(jsonPath("$.data.discountValue").value(0));

        // SHIPPING FIXED 15k with minOrderAmount = 100k
        Map<String, Object> fixedShip = voucherPayload(
                "SHIP15K", "Giảm 15k phí vận chuyển", "FIXED", 15_000L, null, 100_000L, 10, startsAt, endsAt, true
        );
        fixedShip.put("voucherScope", "SHIPPING");
        mockMvc.perform(post(ADMIN_VOUCHERS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fixedShip)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.voucherScope").value("SHIPPING"));

        // SHIPPING PERCENT 50% with minOrderAmount = 150k
        Map<String, Object> pctShip = voucherPayload(
                "SHIP50PCT", "Giảm 50% phí vận chuyển", "PERCENT", 50L, 20_000L, 150_000L, 10, startsAt, endsAt, true
        );
        pctShip.put("voucherScope", "SHIPPING");
        mockMvc.perform(post(ADMIN_VOUCHERS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pctShip)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.voucherScope").value("SHIPPING"));

        // Preview FREE_SHIP below minOrderAmount (180k < 200k) -> 400
        mockMvc.perform(post(PUBLIC_VOUCHERS + "/preview")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "FREESHIP200",
                                "subtotal", 180_000L,
                                "shippingFee", 30_000L
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Preview FREE_SHIP meeting minOrderAmount -> discounts full 30_000 shipping fee
        mockMvc.perform(post(PUBLIC_VOUCHERS + "/preview")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "FREESHIP200",
                                "subtotal", 250_000L,
                                "shippingFee", 30_000L
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.voucherScope").value("SHIPPING"))
                .andExpect(jsonPath("$.data.discountType").value("FREE_SHIP"))
                .andExpect(jsonPath("$.data.discountAmount").value(30_000L));

        // Preview FIXED shipping > shippingFee caps at shippingFee (25_000 -> 15_000, 10_000 -> 10_000)
        mockMvc.perform(post(PUBLIC_VOUCHERS + "/preview")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "SHIP15K",
                                "subtotal", 150_000L,
                                "shippingFee", 10_000L
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.discountAmount").value(10_000L));

        // Preview PERCENT shipping (50% of 30_000 = 15_000)
        mockMvc.perform(post(PUBLIC_VOUCHERS + "/preview")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "SHIP50PCT",
                                "subtotal", 150_000L,
                                "shippingFee", 30_000L
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.discountAmount").value(15_000L));

        // Sanity check persisted scope via repository
        assertThat(voucherRepository.findByCodeIgnoreCase("FREESHIP200").orElseThrow().getVoucherScope())
                .isEqualTo(VoucherScope.SHIPPING);
    }

    private Map<String, Object> voucherPayload(
            String code,
            String name,
            String discountType,
            long discountValue,
            Long maxDiscountAmount,
            long minOrderAmount,
            int usageLimit,
            Instant startsAt,
            Instant endsAt,
            boolean isActive
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("name", name);
        body.put("description", "Voucher test");
        body.put("discountType", discountType);
        body.put("discountValue", discountValue);
        if (maxDiscountAmount != null) {
            body.put("maxDiscountAmount", maxDiscountAmount);
        }
        body.put("minOrderAmount", minOrderAmount);
        body.put("usageLimit", usageLimit);
        body.put("startsAt", startsAt.toString());
        body.put("endsAt", endsAt.toString());
        body.put("isActive", isActive);
        return body;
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
