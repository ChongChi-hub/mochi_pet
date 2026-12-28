package com.petcare.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.booking.domain.PriceRuleSpecies;
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.repository.ServiceItemRepository;
import com.petcare.booking.repository.ServicePriceRuleRepository;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import com.petcare.catalog.repository.CategoryRepository;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.security.JwtService;
import com.petcare.pet.domain.Pet;
import com.petcare.common.domain.PetSpecies;
import com.petcare.pet.repository.PetRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.common.domain.MembershipTier;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import com.petcare.voucher.domain.Voucher;
import com.petcare.voucher.domain.VoucherDiscountType;
import com.petcare.voucher.repository.VoucherRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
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
class MembershipIntegrationTest extends AbstractIntegrationTest {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private VoucherRepository voucherRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private ServiceItemRepository serviceItemRepository;

    @Autowired
    private ServicePriceRuleRepository servicePriceRuleRepository;

    @Autowired
    private StaffShiftRepository staffShiftRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();
    private final List<Long> createdVoucherIds = new ArrayList<>();
    private final List<Long> createdServiceIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        if (!createdUserIds.isEmpty()) {
            String ph = placeholders(createdUserIds.size());
            Object[] args = createdUserIds.toArray();
            jdbcTemplate.update("DELETE FROM membership_transactions WHERE user_id IN (" + ph + ")", args);
            jdbcTemplate.update("DELETE FROM notifications WHERE user_id IN (" + ph + ")", args);
            jdbcTemplate.update(
                    "DELETE FROM payments WHERE order_id IN (SELECT id FROM orders WHERE user_id IN (" + ph + "))",
                    args
            );
            jdbcTemplate.update(
                    "DELETE FROM payments WHERE booking_id IN (SELECT id FROM bookings WHERE customer_id IN (" + ph + "))",
                    args
            );
            jdbcTemplate.update(
                    "DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE user_id IN (" + ph + "))",
                    args
            );
            jdbcTemplate.update("DELETE FROM orders WHERE user_id IN (" + ph + ")", args);
            jdbcTemplate.update(
                    "DELETE FROM cart_items WHERE cart_id IN (SELECT id FROM carts WHERE user_id IN (" + ph + "))",
                    args
            );
            jdbcTemplate.update("DELETE FROM carts WHERE user_id IN (" + ph + ")", args);
            jdbcTemplate.update("DELETE FROM bookings WHERE customer_id IN (" + ph + ")", args);
            jdbcTemplate.update("DELETE FROM staff_shifts WHERE staff_id IN (" + ph + ")", args);
            jdbcTemplate.update("DELETE FROM pets WHERE owner_id IN (" + ph + ")", args);
        }
        if (!createdServiceIds.isEmpty()) {
            String ph = placeholders(createdServiceIds.size());
            Object[] args = createdServiceIds.toArray();
            jdbcTemplate.update("DELETE FROM service_price_rules WHERE service_id IN (" + ph + ")", args);
            jdbcTemplate.update("DELETE FROM services WHERE id IN (" + ph + ")", args);
        }
        if (!createdProductIds.isEmpty()) {
            String ph = placeholders(createdProductIds.size());
            Object[] args = createdProductIds.toArray();
            jdbcTemplate.update(
                    "DELETE FROM inventory_movements WHERE variant_id IN (SELECT id FROM product_variants WHERE product_id IN (" + ph + "))",
                    args
            );
            jdbcTemplate.update("DELETE FROM product_variants WHERE product_id IN (" + ph + ")", args);
            jdbcTemplate.update("DELETE FROM products WHERE id IN (" + ph + ")", args);
        }
        if (!createdVoucherIds.isEmpty()) {
            String ph = placeholders(createdVoucherIds.size());
            jdbcTemplate.update("DELETE FROM vouchers WHERE id IN (" + ph + ")", createdVoucherIds.toArray());
        }
        if (!createdUserIds.isEmpty()) {
            String ph = placeholders(createdUserIds.size());
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + ph + ")", createdUserIds.toArray());
        }
        createdUserIds.clear();
        createdProductIds.clear();
        createdVoucherIds.clear();
        createdServiceIds.clear();
    }

    @Test
    void lifetimeMembership_accumulatesAcrossPosOnlineSpa_stacksWithVoucher_andSupportsPosPhoneLookup()
            throws Exception {
        String phoneSuffix = String.format("%06d", (int) (Math.random() * 900_000) + 100_000);
        String uniquePhone = "0977" + phoneSuffix;

        TestUser customer = createTestUser("mem.cust", UserRole.CUSTOMER, uniquePhone, "Tran Minh Member");
        TestUser sales = createTestUser("mem.sales", UserRole.SALES, "0901112223", "Sale Counter");
        TestUser groomer = createTestUser("mem.groomer", UserRole.GROOMER, null, "Groomer Pro");

        Product product = createProduct("Thuc an cao cap Member");
        ProductVariant expensivePack = createVariant(product, "Bao 10kg", 2_500_000L, 10);
        ProductVariant smallPack = createVariant(product, "Goi 1kg", 500_000L, 10);

        Voucher voucher = createFixedVoucher(50_000L);

        // 1. Sales looks up customer by partial phone digits at POS
        mockMvc.perform(get("/api/v1/admin/orders/pos/customers")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .param("q", phoneSuffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(customer.user().getId()))
                .andExpect(jsonPath("$.data[0].phone").value(uniquePhone))
                .andExpect(jsonPath("$.data[0].membershipTier").value("BRONZE"))
                .andExpect(jsonPath("$.data[0].discountPercent").value(0));

        // 2. POS cash order of 2,500,000 VND linked to customer -> upgrades BRONZE -> SILVER (2%)
        String posSilverBody = objectMapper.writeValueAsString(Map.of(
                "items", List.of(Map.of("variantId", expensivePack.getId(), "quantity", 1)),
                "paymentMethod", "CASH",
                "customerId", customer.user().getId()
        ));
        mockMvc.perform(post("/api/v1/admin/orders/pos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(posSilverBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.order.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.order.total").value(2_500_000L));

        User afterPos = userRepository.findById(customer.user().getId()).orElseThrow();
        assertThat(afterPos.getTotalSpent()).isEqualTo(2_500_000L);
        assertThat(afterPos.getMembershipTier()).isEqualTo(MembershipTier.SILVER);

        // 3. Second POS purchase stacks SILVER (2% = 10,000) + Fixed Voucher (50,000) on 500,000 -> total 440,000
        String posStackBody = objectMapper.writeValueAsString(Map.of(
                "items", List.of(Map.of("variantId", smallPack.getId(), "quantity", 1)),
                "paymentMethod", "CASH",
                "customerId", customer.user().getId(),
                "voucherCode", voucher.getCode()
        ));
        mockMvc.perform(post("/api/v1/admin/orders/pos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(posStackBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.order.memberTier").value("SILVER"))
                .andExpect(jsonPath("$.data.order.memberDiscount").value(10_000L))
                .andExpect(jsonPath("$.data.order.discount").value(50_000L))
                .andExpect(jsonPath("$.data.order.total").value(440_000L));

        // 4. Online checkout also automatically applies SILVER 2% discount (10,000) + stackable and accumulates on completion
        mockMvc.perform(post("/api/v1/cart/items")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", smallPack.getId(), "quantity", 1))))
                .andExpect(status().isOk());

        MvcResult onlineRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Tran Minh Member",
                                "receiverPhone", uniquePhone,
                                "shippingAddress", "123 Le Loi, Q1",
                                "paymentMethod", "COD"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.memberTier").value("SILVER"))
                .andExpect(jsonPath("$.data.memberDiscount").value(10_000L))
                .andExpect(jsonPath("$.data.total").value(490_000L))
                .andReturn();
        String onlineCode = readData(onlineRes).path("code").asText();

        // Advance online order to READY_FOR_SHIPPING -> SHIPPER accept & complete -> spend adds 490,000 (shipping 0 >= 500k subtotal)
        mockMvc.perform(putStatus("/api/v1/admin/orders/" + onlineCode + "/status", sales, "PROCESSING"))
                .andExpect(status().isOk());
        mockMvc.perform(putStatus("/api/v1/admin/orders/" + onlineCode + "/status", sales, "READY_FOR_SHIPPING"))
                .andExpect(status().isOk());
        TestUser shipper = createTestUser("mem.shipper", UserRole.SHIPPER, null, "Shipper");
        mockMvc.perform(post("/api/v1/shipper/orders/" + onlineCode + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/shipper/orders/" + onlineCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper)))
                .andExpect(status().isOk());

        // 5. Spa booking quotes with SILVER 2% discount (2,000,000 -> 1,960,000), deposit 30% + cash 70%, and upgrades to GOLD on completion
        Pet pet = createPet(customer.user(), "Miu", PetSpecies.DOG, new BigDecimal("6.00"));
        ServiceItem service = createSpaService("Spa VIP Member", 2_000_000L);
        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        saveShift(groomer.user(), (short) targetDate.getDayOfWeek().getValue());
        Instant startTime = targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant();

        mockMvc.perform(get("/api/v1/services/" + service.getId() + "/quote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .param("petId", pet.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originalPrice").value(2_000_000L))
                .andExpect(jsonPath("$.data.memberDiscount").value(40_000L))
                .andExpect(jsonPath("$.data.price").value(1_960_000L));

        // Total lifetime spend so far: 2,500,000 + 440,000 + 490,000 = 3,430,000
        // Create and settle Spa booking -> 3,430,000 + 1,960,000 = 5,390,000 (>= 5,000,000 => GOLD!)
        MvcResult bkgRes = mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "petId", pet.getId(),
                                "serviceId", service.getId(),
                                "groomerId", groomer.user().getId(),
                                "startTime", startTime.toString()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.originalAmount").value(2_000_000L))
                .andExpect(jsonPath("$.data.memberDiscount").value(40_000L))
                .andExpect(jsonPath("$.data.totalAmount").value(1_960_000L))
                .andReturn();
        String bookingCode = readData(bkgRes).path("code").asText();

        // Confirm deposit directly for test, check in, start, pay 70% at counter as SALES, complete as GROOMER
        jdbcTemplate.update(
                "UPDATE bookings SET status = 'CONFIRMED' WHERE code = ?",
                bookingCode
        );
        jdbcTemplate.update(
                "INSERT INTO payments (booking_id, payment_type, provider, txn_ref, amount, status, paid_at) " +
                        "VALUES ((SELECT id FROM bookings WHERE code = ?), 'BOOKING_DEPOSIT', 'CASH', ?, ?, 'SUCCESS', NOW())",
                bookingCode,
                "DEP-TEST-" + UUID.randomUUID().toString().substring(0, 8),
                588_000L
        );

        mockMvc.perform(putStatus("/api/v1/admin/bookings/" + bookingCode + "/status", sales, "CHECKED_IN"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/start")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/admin/bookings/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"CASH\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isOk());

        // Check /api/v1/users/me/membership reflects GOLD (4%), 5,390,000 totalSpent, and 3 ledger transactions
        mockMvc.perform(get("/api/v1/users/me/membership")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentTier").value("GOLD"))
                .andExpect(jsonPath("$.data.currentTierLabel").value("Vàng"))
                .andExpect(jsonPath("$.data.discountPercent").value(4))
                .andExpect(jsonPath("$.data.totalSpent").value(5_390_000L))
                .andExpect(jsonPath("$.data.nextTier").value("PLATINUM"))
                .andExpect(jsonPath("$.data.remainingToNextTier").value(6_610_000L))
                .andExpect(jsonPath("$.data.recentTransactions.length()").value(4));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder putStatus(
            String url,
            TestUser actor,
            String statusValue
    ) throws Exception {
        return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("status", statusValue)));
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private String bearer(TestUser testUser) {
        return "Bearer " + testUser.accessToken();
    }

    private TestUser createTestUser(String prefix, UserRole role, String phone, String fullName) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = new User();
        user.setEmail(prefix + "." + suffix + "@petcare.local");
        user.setPasswordHash(passwordEncoder.encode("Password@123"));
        user.setFullName(fullName);
        user.setPhone(phone);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        return new TestUser(saved, jwtService.generateAccessToken(saved));
    }

    private Product createProduct(String name) {
        Category category = categoryRepository.findAllByOrderByIdAsc().stream().findFirst().orElseThrow();
        Product product = new Product();
        product.setCategory(category);
        product.setName(name);
        product.setSlug("mem-prod-" + UUID.randomUUID().toString().substring(0, 8));
        product.setDescription("Membership test product");
        product.setTargetSpecies(TargetSpecies.DOG);
        product.setTargetAgeGroup(TargetAgeGroup.ALL);
        product.setConsumable(true);
        product.setStatus(ProductStatus.ACTIVE);
        Product saved = productRepository.saveAndFlush(product);
        createdProductIds.add(saved.getId());
        return saved;
    }

    private ProductVariant createVariant(Product product, String name, long price, int stock) {
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setName(name);
        variant.setSku("MEM-SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        variant.setPrice(price);
        variant.setStockQty(stock);
        return productVariantRepository.saveAndFlush(variant);
    }

    private Voucher createFixedVoucher(long discountValue) {
        Voucher v = new Voucher();
        v.setCode("MEM" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        v.setName("Giam " + discountValue);
        v.setDiscountType(VoucherDiscountType.FIXED);
        v.setDiscountValue(discountValue);
        v.setMinOrderAmount(0L);
        v.setUsageLimit(10);
        v.setUsedCount(0);
        v.setStartsAt(Instant.now().minus(1, ChronoUnit.DAYS));
        v.setEndsAt(Instant.now().plus(7, ChronoUnit.DAYS));
        v.setActive(true);
        Voucher saved = voucherRepository.saveAndFlush(v);
        createdVoucherIds.add(saved.getId());
        return saved;
    }

    private Pet createPet(User owner, String name, PetSpecies species, BigDecimal weightKg) {
        Pet pet = new Pet();
        pet.setOwner(owner);
        pet.setName(name);
        pet.setSpecies(species);
        pet.setWeightKg(weightKg);
        return petRepository.saveAndFlush(pet);
    }

    private ServiceItem createSpaService(String name, long price) {
        ServiceItem item = new ServiceItem();
        item.setName(name);
        item.setType(ServiceType.SPA);
        item.setDescription("Spa membership test");
        item.setActive(true);
        ServiceItem savedService = serviceItemRepository.saveAndFlush(item);
        createdServiceIds.add(savedService.getId());

        ServicePriceRule rule = new ServicePriceRule();
        rule.setService(savedService);
        rule.setSpecies(PriceRuleSpecies.ALL);
        rule.setMinWeightKg(BigDecimal.ZERO);
        rule.setMaxWeightKg(new BigDecimal("50.00"));
        rule.setPrice(price);
        rule.setDurationMinutes(60);
        servicePriceRuleRepository.saveAndFlush(rule);
        return savedService;
    }

    private void saveShift(User groomer, short dayOfWeek) {
        StaffShift shift = new StaffShift();
        shift.setStaffId(groomer.getId());
        shift.setDayOfWeek(dayOfWeek);
        shift.setStartTime(LocalTime.of(8, 0));
        shift.setEndTime(LocalTime.of(18, 0));
        staffShiftRepository.saveAndFlush(shift);
    }

    private static String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private record TestUser(User user, String accessToken) {
    }
}
