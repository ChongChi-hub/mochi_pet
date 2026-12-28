package com.petcare.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.booking.domain.Booking;
import com.petcare.common.domain.BookingStatus;
import com.petcare.booking.domain.PriceRuleSpecies;
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.dto.AvailabilityResponse;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.repository.ServiceItemRepository;
import com.petcare.booking.repository.ServicePriceRuleRepository;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.booking.service.BookingAvailabilityService;
import com.petcare.booking.service.ServiceCatalogService;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import com.petcare.common.security.JwtService;
import com.petcare.pet.domain.Pet;
import com.petcare.common.domain.PetSpecies;
import com.petcare.pet.repository.PetRepository;
import com.petcare.pet.service.PetAccessPolicy;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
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
class ServiceAndAvailabilityIntegrationTest extends AbstractIntegrationTest {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private ServiceItemRepository serviceItemRepository;

    @Autowired
    private ServicePriceRuleRepository servicePriceRuleRepository;

    @Autowired
    private StaffShiftRepository staffShiftRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private IdentityPort identityPort;

    @Autowired
    private ServiceCatalogService serviceCatalogService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdBookingIds = new ArrayList<>();
    private final List<Long> createdServiceIds = new ArrayList<>();
    private final List<Long> createdPetIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        if (!createdBookingIds.isEmpty()) {
            String placeholders = placeholders(createdBookingIds.size());
            jdbcTemplate.update("DELETE FROM bookings WHERE id IN (" + placeholders + ")", createdBookingIds.toArray());
            createdBookingIds.clear();
        }
        if (!createdServiceIds.isEmpty()) {
            String placeholders = placeholders(createdServiceIds.size());
            jdbcTemplate.update("DELETE FROM service_price_rules WHERE service_id IN (" + placeholders + ")", createdServiceIds.toArray());
            jdbcTemplate.update("DELETE FROM services WHERE id IN (" + placeholders + ")", createdServiceIds.toArray());
            createdServiceIds.clear();
        }
        if (!createdPetIds.isEmpty()) {
            String placeholders = placeholders(createdPetIds.size());
            jdbcTemplate.update("DELETE FROM pets WHERE id IN (" + placeholders + ")", createdPetIds.toArray());
            createdPetIds.clear();
        }
        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            Object[] args = createdUserIds.toArray();
            jdbcTemplate.update("DELETE FROM staff_shifts WHERE staff_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", args);
            createdUserIds.clear();
        }
    }

    @Test
    void publicCatalog_listsOnlyActiveServices_filtersByType_andHidesInactiveServiceDetail() throws Exception {
        ServiceItem inactiveService = new ServiceItem();
        inactiveService.setName("Dich vu an tam thoi");
        inactiveService.setType(ServiceType.SPA);
        inactiveService.setDescription("Tam ngung");
        inactiveService.setActive(false);
        inactiveService = serviceItemRepository.save(inactiveService);
        createdServiceIds.add(inactiveService.getId());

        MvcResult listResult = mockMvc.perform(get("/api/v1/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andReturn();

        JsonNode servicesNode = objectMapper.readTree(listResult.getResponse().getContentAsString()).path("data");
        List<Long> returnedIds = new ArrayList<>();
        Long spaServiceId = null;
        for (JsonNode node : servicesNode) {
            returnedIds.add(node.path("id").asLong());
            if ("Tắm Vệ Sinh Giáng Sinh".equals(node.path("name").asText())) {
                spaServiceId = node.path("id").asLong();
                assertThat(node.path("minPrice").asLong()).isEqualTo(160000L);
                assertThat(node.path("maxPrice").asLong()).isEqualTo(360000L);
                assertThat(node.path("minDurationMinutes").asInt()).isEqualTo(60);
                assertThat(node.path("priceRulesCount").asInt()).isEqualTo(5);
            }
        }
        assertThat(spaServiceId).isNotNull();
        assertThat(returnedIds).doesNotContain(inactiveService.getId());

        mockMvc.perform(get("/api/v1/services").param("type", "HOTEL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].type").value("HOTEL"));

        mockMvc.perform(get("/api/v1/services/{id}", spaServiceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(spaServiceId))
                .andExpect(jsonPath("$.data.priceRules.length()").value(5));

        mockMvc.perform(get("/api/v1/services/{id}", inactiveService.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void quoteForCustomerPet_matchesSpeciesAndWeight_handlesFallbackAndErrors() throws Exception {
        TestUser customer = createTestUser("quote.customer@mochipet.local", "Customer Quote", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser otherCustomer = createTestUser("quote.other@mochipet.local", "Other Customer", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser admin = createTestUser("quote.admin@mochipet.local", "Admin Quote", UserRole.ADMIN, UserStatus.ACTIVE);

        Pet smallDog = createTestPet(customer.user(), "Bong", PetSpecies.DOG, new BigDecimal("4.50"));
        Pet heavyCat = createTestPet(customer.user(), "Miu", PetSpecies.CAT, new BigDecimal("5.00"));
        Pet otherPet = createTestPet(customer.user(), "Bambi", PetSpecies.OTHER, new BigDecimal("3.00"));
        Pet weightlessPet = createTestPet(customer.user(), "Zero", PetSpecies.DOG, null);
        Pet foreignPet = createTestPet(otherCustomer.user(), "Foreign", PetSpecies.DOG, new BigDecimal("4.00"));

        ServiceItem spaService = serviceItemRepository.findByIsActiveTrueOrderByIdAsc().stream()
                .filter(s -> "Tắm Vệ Sinh Giáng Sinh".equals(s.getName()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(get("/api/v1/services/{id}/quote", spaService.getId())
                        .param("petId", smallDog.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.serviceId").value(spaService.getId()))
                .andExpect(jsonPath("$.data.petId").value(smallDog.getId()))
                .andExpect(jsonPath("$.data.price").value(180000))
                .andExpect(jsonPath("$.data.depositAmount").value(54000))
                .andExpect(jsonPath("$.data.balanceAmount").value(126000))
                .andExpect(jsonPath("$.data.durationMinutes").value(60));

        mockMvc.perform(get("/api/v1/services/{id}/quote", spaService.getId())
                        .param("petId", heavyCat.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.price").value(230000))
                .andExpect(jsonPath("$.data.depositAmount").value(69000))
                .andExpect(jsonPath("$.data.balanceAmount").value(161000));

        // Custom service with DOG-specific rule AND ALL fallback rule
        ServiceItem customService = createCustomService("Combo ALL + DOG", ServiceType.GROOMING, true);
        createPriceRule(customService, PriceRuleSpecies.ALL, "0.00", "10.00", 200000L, 45);
        createPriceRule(customService, PriceRuleSpecies.DOG, "0.00", "10.00", 250000L, 60);

        mockMvc.perform(get("/api/v1/services/{id}/quote", customService.getId())
                        .param("petId", smallDog.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.price").value(250000))
                .andExpect(jsonPath("$.data.durationMinutes").value(60));

        mockMvc.perform(get("/api/v1/services/{id}/quote", customService.getId())
                        .param("petId", otherPet.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.price").value(200000))
                .andExpect(jsonPath("$.data.depositAmount").value(60000))
                .andExpect(jsonPath("$.data.balanceAmount").value(140000))
                .andExpect(jsonPath("$.data.durationMinutes").value(45));

        // Unmatched rule (weight 5.00 on service with only 0..10 ALL? Use 15kg pet!)
        Pet giantPet = createTestPet(customer.user(), "Bear", PetSpecies.OTHER, new BigDecimal("15.00"));
        mockMvc.perform(get("/api/v1/services/{id}/quote", customService.getId())
                        .param("petId", giantPet.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Missing weight
        mockMvc.perform(get("/api/v1/services/{id}/quote", spaService.getId())
                        .param("petId", weightlessPet.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Foreign pet -> 404
        mockMvc.perform(get("/api/v1/services/{id}/quote", spaService.getId())
                        .param("petId", foreignPet.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isNotFound());

        // Non-CUSTOMER -> 403
        mockMvc.perform(get("/api/v1/services/{id}/quote", spaService.getId())
                        .param("petId", smallDog.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminServicesPriceRulesAndShifts_crudAndValidation_enforcesAdminRbac() throws Exception {
        TestUser admin = createTestUser("svc.admin@mochipet.local", "Admin Svc", UserRole.ADMIN, UserStatus.ACTIVE);
        TestUser sales = createTestUser("svc.sales@mochipet.local", "Sales Svc", UserRole.SALES, UserStatus.ACTIVE);
        TestUser customer = createTestUser("svc.customer@mochipet.local", "Cust Svc", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser groomer = createTestUser("svc.groomer@mochipet.local", "Groomer Active", UserRole.GROOMER, UserStatus.ACTIVE);
        createTestUser("svc.groomer.inactive@mochipet.local", "Groomer Inactive", UserRole.GROOMER, UserStatus.LOCKED);

        Map<String, Object> createServicePayload = Map.of(
                "name", "Tắm Thảo Mộc Noel",
                "type", "SPA",
                "description", "Dịch vụ thử nghiệm",
                "active", false
        );

        // RBAC checks
        mockMvc.perform(post("/api/v1/admin/services")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + sales.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createServicePayload)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/shifts/groomers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isForbidden());

        // Admin creates & updates service
        MvcResult createServiceRes = mockMvc.perform(post("/api/v1/admin/services")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createServicePayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Tắm Thảo Mộc Noel"))
                .andExpect(jsonPath("$.data.active").value(false))
                .andReturn();

        Long serviceId = objectMapper.readTree(createServiceRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        createdServiceIds.add(serviceId);

        mockMvc.perform(get("/api/v1/admin/services")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == " + serviceId + ")].active").value(false));

        Map<String, Object> updateServicePayload = Map.of(
                "name", "Tắm Thảo Mộc Noel Pro",
                "type", "GROOMING",
                "description", "Đã cập nhật",
                "active", true
        );
        mockMvc.perform(put("/api/v1/admin/services/{id}", serviceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateServicePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Tắm Thảo Mộc Noel Pro"))
                .andExpect(jsonPath("$.data.type").value("GROOMING"))
                .andExpect(jsonPath("$.data.active").value(true));

        // Invalid price rule (max < min) -> 400
        Map<String, Object> invalidRulePayload = new LinkedHashMap<>();
        invalidRulePayload.put("serviceId", serviceId);
        invalidRulePayload.put("species", "DOG");
        invalidRulePayload.put("minWeightKg", new BigDecimal("10.00"));
        invalidRulePayload.put("maxWeightKg", new BigDecimal("5.00"));
        invalidRulePayload.put("price", 200000);
        invalidRulePayload.put("durationMinutes", 60);

        mockMvc.perform(post("/api/v1/admin/price-rules")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRulePayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Invalid price rule (maxWeightKg >= 1000.00 or > 2 decimals) -> 400 VALIDATION_ERROR (not 500 DB overflow)
        Map<String, Object> oversizedRulePayload = new LinkedHashMap<>(invalidRulePayload);
        oversizedRulePayload.put("minWeightKg", new BigDecimal("0.00"));
        oversizedRulePayload.put("maxWeightKg", new BigDecimal("1000.00"));
        mockMvc.perform(post("/api/v1/admin/price-rules")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(oversizedRulePayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        Map<String, Object> threeDecimalsPayload = new LinkedHashMap<>(invalidRulePayload);
        threeDecimalsPayload.put("minWeightKg", new BigDecimal("5.001"));
        threeDecimalsPayload.put("maxWeightKg", new BigDecimal("10.00"));
        mockMvc.perform(post("/api/v1/admin/price-rules")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(threeDecimalsPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Valid price rule + update
        Map<String, Object> validRulePayload = new LinkedHashMap<>(invalidRulePayload);
        validRulePayload.put("minWeightKg", new BigDecimal("0.00"));
        validRulePayload.put("maxWeightKg", new BigDecimal("8.00"));

        MvcResult ruleRes = mockMvc.perform(post("/api/v1/admin/price-rules")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRulePayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.serviceId").value(serviceId))
                .andExpect(jsonPath("$.data.price").value(200000))
                .andReturn();

        Long ruleId = objectMapper.readTree(ruleRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        validRulePayload.put("price", 240000);
        validRulePayload.put("durationMinutes", 90);
        mockMvc.perform(put("/api/v1/admin/price-rules/{id}", ruleId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRulePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.price").value(240000))
                .andExpect(jsonPath("$.data.durationMinutes").value(90));

        // List active groomers
        mockMvc.perform(get("/api/v1/admin/shifts/groomers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == " + groomer.user().getId() + ")].email").value(groomer.user().getEmail()))
                .andExpect(jsonPath("$.data[?(@.email == 'svc.groomer.inactive@mochipet.local')]").isEmpty());

        // Shift validations: non-GROOMER -> 400
        Map<String, Object> validShifts = Map.of(
                "shifts", List.of(
                        Map.of("dayOfWeek", 1, "startTime", "09:00", "endTime", "18:00"),
                        Map.of("dayOfWeek", 3, "startTime", "10:00", "endTime", "17:00")
                )
        );
        mockMvc.perform(put("/api/v1/admin/shifts/{staffId}", sales.user().getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validShifts)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Duplicate day -> 400
        Map<String, Object> duplicateDayShifts = Map.of(
                "shifts", List.of(
                        Map.of("dayOfWeek", 2, "startTime", "09:00", "endTime", "12:00"),
                        Map.of("dayOfWeek", 2, "startTime", "13:00", "endTime", "18:00")
                )
        );
        mockMvc.perform(put("/api/v1/admin/shifts/{staffId}", groomer.user().getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicateDayShifts)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // endTime <= startTime -> 400
        Map<String, Object> invalidTimeShifts = Map.of(
                "shifts", List.of(
                        Map.of("dayOfWeek", 4, "startTime", "12:00", "endTime", "12:00")
                )
        );
        mockMvc.perform(put("/api/v1/admin/shifts/{staffId}", groomer.user().getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidTimeShifts)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Replace shifts & verify order
        mockMvc.perform(put("/api/v1/admin/shifts/{staffId}", groomer.user().getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validShifts)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].dayOfWeek").value(1))
                .andExpect(jsonPath("$.data[1].dayOfWeek").value(3));

        mockMvc.perform(get("/api/v1/admin/shifts/{staffId}", groomer.user().getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        // Nonexistent staffId -> 404 NOT_FOUND on GET and PUT /api/v1/admin/shifts/{staffId}
        long nonexistentStaffId = 999_999_999L;
        mockMvc.perform(get("/api/v1/admin/shifts/{staffId}", nonexistentStaffId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(put("/api/v1/admin/shifts/{staffId}", nonexistentStaffId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validShifts)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void availabilityEngine_generatesSlotsInsideShifts_excludesActiveBookings_reopensCancelled_andHandlesHotelOverlaps()
            throws Exception {
        TestUser customer = createTestUser("avail.cust@mochipet.local", "Cust Avail", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser sales = createTestUser("avail.sales@mochipet.local", "Sales Avail", UserRole.SALES, UserStatus.ACTIVE);
        TestUser groomer1 = createTestUser("avail.g1@mochipet.local", "Groomer One", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser groomer2 = createTestUser("avail.g2@mochipet.local", "Groomer Two", UserRole.GROOMER, UserStatus.ACTIVE);

        Pet smallDog = createTestPet(customer.user(), "Mochi", PetSpecies.DOG, new BigDecimal("4.00"));
        Pet largeDog = createTestPet(customer.user(), "Alaska", PetSpecies.DOG, new BigDecimal("20.00"));

        ServiceItem spaService = createCustomService("Spa Avail Test", ServiceType.SPA, true);
        createPriceRule(spaService, PriceRuleSpecies.DOG, "0.00", "10.00", 180000L, 60);
        createPriceRule(spaService, PriceRuleSpecies.DOG, "10.01", "50.00", 300000L, 90);

        ServiceItem hotelService = createCustomService("Hotel Avail Test", ServiceType.HOTEL, true);
        createPriceRule(hotelService, PriceRuleSpecies.ALL, "0.00", "50.00", 250000L, 1440);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(5);
        short dayOfWeek = (short) targetDate.getDayOfWeek().getValue();
        short nextDayOfWeek = (short) targetDate.plusDays(1).getDayOfWeek().getValue();

        saveShift(groomer1.user(), dayOfWeek, LocalTime.of(9, 0), LocalTime.of(12, 0));
        saveShift(groomer2.user(), dayOfWeek, LocalTime.of(9, 0), LocalTime.of(11, 0));
        saveShift(groomer1.user(), nextDayOfWeek, LocalTime.of(9, 0), LocalTime.of(11, 0));

        // Non-CUSTOMER -> 403
        mockMvc.perform(get("/api/v1/bookings/availability")
                        .param("serviceId", spaService.getId().toString())
                        .param("date", targetDate.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + sales.accessToken()))
                .andExpect(status().isForbidden());

        // Nonexistent groomerId -> 404 NOT_FOUND
        mockMvc.perform(get("/api/v1/bookings/availability")
                        .param("serviceId", spaService.getId().toString())
                        .param("date", targetDate.toString())
                        .param("groomerId", "999999999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Without petId (min duration = 60): slots 09:00, 09:30, 10:00, 10:30, 11:00
        mockMvc.perform(get("/api/v1/bookings/availability")
                        .param("serviceId", spaService.getId().toString())
                        .param("date", targetDate.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.durationMinutes").value(60))
                .andExpect(jsonPath("$.data.slots.length()").value(5))
                .andExpect(jsonPath("$.data.slots[0].label").value("09:00"))
                .andExpect(jsonPath("$.data.slots[0].availableGroomers.length()").value(2))
                .andExpect(jsonPath("$.data.slots[4].label").value("11:00"))
                .andExpect(jsonPath("$.data.slots[4].availableGroomers.length()").value(1));

        // With largeDog petId (duration = 90): slots up to 10:30 for g1, 09:30 for g2
        mockMvc.perform(get("/api/v1/bookings/availability")
                        .param("serviceId", spaService.getId().toString())
                        .param("date", targetDate.toString())
                        .param("petId", largeDog.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.durationMinutes").value(90))
                .andExpect(jsonPath("$.data.slots.length()").value(4))
                .andExpect(jsonPath("$.data.slots[3].label").value("10:30"));

        // Create CONFIRMED booking for groomer1 [09:30, 10:30) and PENDING_DEPOSIT for groomer2 [09:00, 10:00)
        Booking g1Booking = createBooking(
                "BK-AVAIL-1",
                customer.user(),
                smallDog,
                spaService,
                groomer1.user(),
                targetDate.atTime(9, 30).atZone(VN_ZONE).toInstant(),
                targetDate.atTime(10, 30).atZone(VN_ZONE).toInstant(),
                BookingStatus.CONFIRMED
        );
        Booking g2Booking = createBooking(
                "BK-AVAIL-2",
                customer.user(),
                smallDog,
                spaService,
                groomer2.user(),
                targetDate.atTime(9, 0).atZone(VN_ZONE).toInstant(),
                targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant(),
                BookingStatus.PENDING_DEPOSIT
        );

        // Now for 60m SPA:
        // 09:00 (09:00-10:00): blocked for g1 (09:30-10:30) and g2 (09:00-10:00)
        // 09:30 (09:30-10:30): blocked for g1 and g2
        // 10:00 (10:00-11:00): blocked for g1 (09:30-10:30), OPEN for g2!
        // 10:30 (10:30-11:30): OPEN for g1, outside g2 shift (ends 11:00)
        // 11:00 (11:00-12:00): OPEN for g1
        mockMvc.perform(get("/api/v1/bookings/availability")
                        .param("serviceId", spaService.getId().toString())
                        .param("date", targetDate.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slots.length()").value(3))
                .andExpect(jsonPath("$.data.slots[0].label").value("10:00"))
                .andExpect(jsonPath("$.data.slots[0].availableGroomers[0].id").value(groomer2.user().getId()))
                .andExpect(jsonPath("$.data.slots[1].label").value("10:30"))
                .andExpect(jsonPath("$.data.slots[1].availableGroomers[0].id").value(groomer1.user().getId()))
                .andExpect(jsonPath("$.data.slots[2].label").value("11:00"));

        // Filter by groomerId = groomer1 -> only 10:30 and 11:00
        mockMvc.perform(get("/api/v1/bookings/availability")
                        .param("serviceId", spaService.getId().toString())
                        .param("date", targetDate.toString())
                        .param("groomerId", groomer1.user().getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slots.length()").value(2))
                .andExpect(jsonPath("$.data.slots[0].label").value("10:30"));

        // Cancel g1Booking -> 09:00, 09:30, 10:00 reopen for groomer1!
        g1Booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(g1Booking);

        mockMvc.perform(get("/api/v1/bookings/availability")
                        .param("serviceId", spaService.getId().toString())
                        .param("date", targetDate.toString())
                        .param("groomerId", groomer1.user().getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slots.length()").value(5));

        // HOTEL 1440m test: cancel g2Booking, create HOTEL booking for groomer1 [day 09:30, day+1 09:30)
        g2Booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(g2Booking);

        Booking hotelBooking = createBooking(
                "BK-HOTEL-1",
                customer.user(),
                smallDog,
                hotelService,
                groomer1.user(),
                targetDate.atTime(9, 30).atZone(VN_ZONE).toInstant(),
                targetDate.plusDays(1).atTime(9, 30).atZone(VN_ZONE).toInstant(),
                BookingStatus.CONFIRMED
        );

        // On targetDate for groomer1, every check-in slot (09:00..11:30) has [slot, slot+1440m) overlapping [09:30, next 09:30) -> 0 slots
        mockMvc.perform(get("/api/v1/bookings/availability")
                        .param("serviceId", hotelService.getId().toString())
                        .param("date", targetDate.toString())
                        .param("groomerId", groomer1.user().getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.durationMinutes").value(1440))
                .andExpect(jsonPath("$.data.slots.length()").value(0));

        // On targetDate + 1 for groomer1 (shift 09:00-11:00 -> check-in slots 09:00, 09:30, 10:00, 10:30):
        // 09:00 overlaps [09:30, next 09:30), while 09:30, 10:00, 10:30 do NOT overlap!
        mockMvc.perform(get("/api/v1/bookings/availability")
                        .param("serviceId", hotelService.getId().toString())
                        .param("date", targetDate.plusDays(1).toString())
                        .param("groomerId", groomer1.user().getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slots.length()").value(3))
                .andExpect(jsonPath("$.data.slots[0].label").value("09:30"))
                .andExpect(jsonPath("$.data.slots[2].label").value("10:30"));

        // Verify findAvailableGroomersForWindow reuses the exact same HOTEL check-in boundary & overlap rules
        assertThat(clockedOrDefaultAvailableIds(
                hotelService,
                targetDate.plusDays(1).atTime(10, 30).atZone(VN_ZONE).toInstant(),
                targetDate.plusDays(2).atTime(10, 30).atZone(VN_ZONE).toInstant(),
                null
        )).containsExactly(groomer1.user().getId());

        // Cancel hotelBooking before testing 15-minute lead-time cutoff for groomer1 on targetDate
        hotelBooking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(hotelBooking);

        // Verify 15-minute lead-time cutoff with deterministic Clock
        Instant fixedNow = targetDate.atTime(9, 46).atZone(VN_ZONE).toInstant();
        BookingAvailabilityService clockedService = new BookingAvailabilityService(
                servicePriceRuleRepository,
                staffShiftRepository,
                bookingRepository,
                identityPort,
                serviceCatalogService,
                Clock.fixed(fixedNow, VN_ZONE)
        );
        // At 09:46, +15m = 10:01 -> 09:00, 09:30, 10:00 are excluded; 10:30 and 11:00 remain for groomer1!
        AvailabilityResponse clockedResponse = clockedService.getAvailability(
                spaService.getId(),
                targetDate,
                null,
                groomer1.user().getId(),
                null
        );
        assertThat(clockedResponse.slots()).extracting(s -> s.label()).containsExactly("10:30", "11:00");
        assertThat(clockedResponse.groomers())
                .extracting(g -> g.id())
                .contains(groomer1.user().getId());

        // Even on a day with zero shifts configured for any groomer, active groomers are still returned for filter dropdown
        LocalDate offDay = targetDate.plusDays(3);
        AvailabilityResponse offDayResponse = clockedService.getAvailability(
                spaService.getId(),
                offDay,
                null,
                null,
                null
        );
        assertThat(offDayResponse.slots()).isEmpty();
        assertThat(offDayResponse.groomers())
                .extracting(g -> g.id())
                .contains(groomer1.user().getId());

        // Admin deleteService rejects when bookings exist (409 CONFLICT), deletes price rule and unused service cleanly
        TestUser delAdmin = createTestUser("del.admin@mochipet.local", "Del Admin", UserRole.ADMIN, UserStatus.ACTIVE);
        mockMvc.perform(delete("/api/v1/admin/services/{id}", spaService.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + delAdmin.accessToken()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        ServiceItem disposable = createCustomService("Dịch vụ xóa thử", ServiceType.SPA, true);
        ServicePriceRule disposableRule = createPriceRule(disposable, PriceRuleSpecies.DOG, "0.00", "10.00", 50_000L, 30);

        mockMvc.perform(delete("/api/v1/admin/price-rules/{id}", disposableRule.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + delAdmin.accessToken()))
                .andExpect(status().isOk());
        assertThat(servicePriceRuleRepository.findById(disposableRule.getId())).isEmpty();

        mockMvc.perform(delete("/api/v1/admin/services/{id}", disposable.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + delAdmin.accessToken()))
                .andExpect(status().isOk());
        assertThat(serviceItemRepository.findById(disposable.getId())).isEmpty();
        createdServiceIds.remove(disposable.getId());
    }

    private List<Long> clockedOrDefaultAvailableIds(
            ServiceItem service,
            Instant startTime,
            Instant endTime,
            Long requestedGroomerId
    ) {
        BookingAvailabilityService helperService = new BookingAvailabilityService(
                servicePriceRuleRepository,
                staffShiftRepository,
                bookingRepository,
                identityPort,
                serviceCatalogService,
                Clock.systemUTC()
        );
        return helperService.findAvailableGroomersForWindow(service, startTime, endTime, requestedGroomerId)
                .stream()
                .map(UserSnapshot::id)
                .toList();
    }

    private ServiceItem createCustomService(String name, ServiceType type, boolean active) {
        ServiceItem service = new ServiceItem();
        service.setName(name);
        service.setType(type);
        service.setDescription("Custom test service");
        service.setActive(active);
        service = serviceItemRepository.save(service);
        createdServiceIds.add(service.getId());
        return service;
    }

    private ServicePriceRule createPriceRule(
            ServiceItem service,
            PriceRuleSpecies species,
            String minKg,
            String maxKg,
            long price,
            int durationMinutes
    ) {
        ServicePriceRule rule = new ServicePriceRule();
        rule.setService(service);
        rule.setSpecies(species);
        rule.setMinWeightKg(new BigDecimal(minKg));
        rule.setMaxWeightKg(new BigDecimal(maxKg));
        rule.setPrice(price);
        rule.setDurationMinutes(durationMinutes);
        return servicePriceRuleRepository.save(rule);
    }

    private StaffShift saveShift(User groomer, short dayOfWeek, LocalTime start, LocalTime end) {
        StaffShift shift = new StaffShift();
        shift.setStaffId(groomer.getId());
        shift.setDayOfWeek(dayOfWeek);
        shift.setStartTime(start);
        shift.setEndTime(end);
        return staffShiftRepository.save(shift);
    }

    private Booking createBooking(
            String code,
            User customer,
            Pet pet,
            ServiceItem service,
            User groomer,
            Instant startTime,
            Instant endTime,
            BookingStatus status
    ) {
        Booking booking = new Booking();
        booking.setCode(code);
        booking.setCustomerId(customer.getId());
        booking.setCustomerName(customer.getFullName());
        booking.setCustomerPhone(customer.getPhone());
        booking.setPetId(pet.getId());
        booking.setPetName(pet.getName());
        booking.setPetSpecies(pet.getSpecies());
        booking.setPetWeightKg(pet.getWeightKg());
        booking.setService(service);
        booking.setGroomerId(groomer.getId());
        booking.setGroomerName(groomer.getFullName());
        booking.setGroomerEmail(groomer.getEmail());
        booking.setStartTime(startTime);
        booking.setEndTime(endTime);
        booking.setStatus(status);
        booking.setTotalAmount(200000L);
        booking.setDepositAmount(60000L);
        booking.setHoldExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
        booking = bookingRepository.save(booking);
        createdBookingIds.add(booking.getId());
        return booking;
    }

    private Pet createTestPet(User owner, String name, PetSpecies species, BigDecimal weightKg) {
        Pet pet = new Pet();
        pet.setOwner(owner);
        pet.setName(name);
        pet.setSpecies(species);
        pet.setWeightKg(weightKg);
        pet = petRepository.save(pet);
        createdPetIds.add(pet.getId());
        return pet;
    }

    private TestUser createTestUser(String email, String fullName, UserRole role, UserStatus status) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        user.setFullName(fullName);
        user.setPhone("0901234567");
        user.setRole(role);
        user.setStatus(status);
        user = userRepository.save(user);
        createdUserIds.add(user.getId());
        return new TestUser(user, jwtService.generateAccessToken(user));
    }

    private String placeholders(int count) {
        return String.join(",", java.util.Collections.nCopies(count, "?"));
    }

    private record TestUser(User user, String accessToken) {
    }
}
