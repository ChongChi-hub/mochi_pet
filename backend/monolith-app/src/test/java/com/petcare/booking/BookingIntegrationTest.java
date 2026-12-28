package com.petcare.booking;

import static org.assertj.core.api.Assertions.assertThat;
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
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.repository.ServiceItemRepository;
import com.petcare.booking.repository.ServicePriceRuleRepository;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.booking.service.BookingService;
import com.petcare.common.security.JwtService;
import com.petcare.payment.domain.Payment;
import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.pet.domain.Pet;
import com.petcare.common.domain.PetSpecies;
import com.petcare.pet.repository.PetRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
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
class BookingIntegrationTest extends AbstractIntegrationTest {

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
    private PaymentRepository paymentRepository;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdServiceIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            Object[] args = createdUserIds.toArray();
            jdbcTemplate.update(
                    "DELETE FROM payments WHERE booking_id IN (SELECT id FROM bookings WHERE customer_id IN ("
                            + placeholders + ") OR groomer_id IN (" + placeholders + "))",
                    concat(args, args)
            );
            jdbcTemplate.update(
                    "DELETE FROM bookings WHERE customer_id IN (" + placeholders + ") OR groomer_id IN (" + placeholders + ")",
                    concat(args, args)
            );
            jdbcTemplate.update("DELETE FROM pets WHERE owner_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM staff_shifts WHERE staff_id IN (" + placeholders + ")", args);
        }
        if (!createdServiceIds.isEmpty()) {
            String placeholders = placeholders(createdServiceIds.size());
            Object[] args = createdServiceIds.toArray();
            jdbcTemplate.update("DELETE FROM service_price_rules WHERE service_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM services WHERE id IN (" + placeholders + ")", args);
            createdServiceIds.clear();
        }
        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
            createdUserIds.clear();
        }
    }

    @Test
    void createBooking_quoteToBooking_autoAssignsAndExplicitGroomer_enforcesLeadTimeAnd23P01SlotTaken()
            throws Exception {
        TestUser customerA = createTestUser("bkg.create.a@petcare.local", "Customer A", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser customerB = createTestUser("bkg.create.b@petcare.local", "Customer B", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser groomer1 = createTestUser("bkg.create.g1@petcare.local", "Groomer One", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser groomer2 = createTestUser("bkg.create.g2@petcare.local", "Groomer Two", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser sales = createTestUser("bkg.create.sales@petcare.local", "Sales User", UserRole.SALES, UserStatus.ACTIVE);

        Pet petA = createPet(customerA.user(), "Mochi", PetSpecies.DOG, new BigDecimal("8.00"));
        Pet petB = createPet(customerB.user(), "Bong", PetSpecies.DOG, new BigDecimal("4.00"));

        ServiceItem spaService = createServiceWithDogRules("Spa Test Giáng Sinh", 260_000L, 60);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        short dow = (short) targetDate.getDayOfWeek().getValue();
        saveShift(groomer1.user(), dow, LocalTime.of(9, 0), LocalTime.of(17, 0));
        saveShift(groomer2.user(), dow, LocalTime.of(9, 0), LocalTime.of(17, 0));

        // 1. Lead time < 15 minutes -> 400 VALIDATION_ERROR
        Instant tooSoon = Instant.now().plus(5, ChronoUnit.MINUTES);
        mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(petA.getId(), spaService.getId(), tooSoon, groomer1.user().getId(), "Too soon")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // 2. Non-groomer user as groomerId -> 400 VALIDATION_ERROR
        Instant slotStart = targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant();
        mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(petA.getId(), spaService.getId(), slotStart, sales.user().getId(), null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // 3. Auto-assign booking 1 -> 201 Created, assigned to groomer1
        MvcResult create1 = mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(petA.getId(), spaService.getId(), slotStart, null, "Be nhat nuoc")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.code").value(org.hamcrest.Matchers.startsWith("BKG-")))
                .andExpect(jsonPath("$.data.status").value("PENDING_DEPOSIT"))
                .andExpect(jsonPath("$.data.totalAmount").value(260_000))
                .andExpect(jsonPath("$.data.depositAmount").value(78_000))
                .andExpect(jsonPath("$.data.paidAmount").value(0))
                .andExpect(jsonPath("$.data.remainingAmount").value(260_000))
                .andExpect(jsonPath("$.data.canCancel").value(true))
                .andExpect(jsonPath("$.data.canReschedule").value(true))
                .andExpect(jsonPath("$.data.groomerId").value(groomer1.user().getId()))
                .andReturn();
        String code1 = readDataCode(create1);

        // 4. Explicit groomer1 on overlapping slot (10:30) -> PostgreSQL 23P01 -> 409 SLOT_TAKEN
        Instant overlapStart = targetDate.atTime(10, 30).atZone(VN_ZONE).toInstant();
        mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(petB.getId(), spaService.getId(), overlapStart, groomer1.user().getId(), null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("SLOT_TAKEN"));

        // 5. Auto-assign booking 2 at 10:00 -> picks groomer2 (201 Created)
        mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(petB.getId(), spaService.getId(), slotStart, null, null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.groomerId").value(groomer2.user().getId()));

        // 6. Auto-assign booking 3 at 10:00 -> all groomers busy -> 409 SLOT_TAKEN
        mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(petA.getId(), spaService.getId(), slotStart, null, null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SLOT_TAKEN"));

        // 7. Customer list & detail ownership check
        mockMvc.perform(get("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .param("status", "PENDING_DEPOSIT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value(code1))
                .andExpect(jsonPath("$.meta.total").value(1));

        mockMvc.perform(get("/api/v1/bookings/" + code1)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void cancelCustomerBooking_pendingDepositMarksPaymentFailed_confirmedOver24hMarksRefundPending_within24hKeepsDepositSuccess()
            throws Exception {
        TestUser customer = createTestUser("bkg.cancel.c@petcare.local", "Cancel Customer", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser groomer = createTestUser("bkg.cancel.g@petcare.local", "Cancel Groomer", UserRole.GROOMER, UserStatus.ACTIVE);
        Pet pet = createPet(customer.user(), "Lu", PetSpecies.DOG, new BigDecimal("7.00"));
        ServiceItem service = createServiceWithDogRules("Cancel Spa", 200_000L, 60);

        LocalDate farDate = LocalDate.now(VN_ZONE).plusDays(3);
        saveShift(groomer.user(), (short) farDate.getDayOfWeek().getValue(), LocalTime.of(8, 0), LocalTime.of(20, 0));
        LocalDate today = LocalDate.now(VN_ZONE);
        saveShift(groomer.user(), (short) today.getDayOfWeek().getValue(), LocalTime.of(0, 0), LocalTime.of(23, 59));
        LocalDate tomorrow = today.plusDays(1);
        saveShift(groomer.user(), (short) tomorrow.getDayOfWeek().getValue(), LocalTime.of(0, 0), LocalTime.of(23, 59));

        // 1. PENDING_DEPOSIT cancel -> payment becomes FAILED and slot is freed
        Instant farSlot = farDate.atTime(10, 0).atZone(VN_ZONE).toInstant();
        MvcResult pendingRes = mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(pet.getId(), service.getId(), farSlot, groomer.user().getId(), null)))
                .andExpect(status().isCreated())
                .andReturn();
        String pendingCode = readDataCode(pendingRes);
        Booking pendingBooking = bookingRepository.findByCode(pendingCode).orElseThrow();
        Payment pendingDeposit = saveBookingPayment(pendingBooking, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, 60_000L, PaymentStatus.PENDING);

        mockMvc.perform(post("/api/v1/bookings/" + pendingCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.canCancel").value(false));

        assertThat(paymentRepository.findById(pendingDeposit.getId()).orElseThrow().getStatus()).isEqualTo(PaymentStatus.FAILED);

        // Slot is now free again; rebook it and confirm (> 24h)
        MvcResult confirmedFarRes = mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(pet.getId(), service.getId(), farSlot, groomer.user().getId(), null)))
                .andExpect(status().isCreated())
                .andReturn();
        String confirmedFarCode = readDataCode(confirmedFarRes);
        Booking confirmedFar = bookingRepository.findByCode(confirmedFarCode).orElseThrow();
        confirmedFar.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.saveAndFlush(confirmedFar);
        Payment farDeposit = saveBookingPayment(confirmedFar, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, 60_000L, PaymentStatus.SUCCESS);

        // 2. Cancel > 24h before startTime -> REFUND_PENDING
        mockMvc.perform(post("/api/v1/bookings/" + confirmedFarCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.payments[0].status").value("REFUND_PENDING"))
                .andExpect(jsonPath("$.data.paidAmount").value(0));

        assertThat(paymentRepository.findById(farDeposit.getId()).orElseThrow().getStatus()).isEqualTo(PaymentStatus.REFUND_PENDING);

        mockMvc.perform(get("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == '" + confirmedFarCode + "')].refundPending").value(true));

        // Cannot cancel twice -> 409 CONFLICT
        mockMvc.perform(post("/api/v1/bookings/" + confirmedFarCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // 3. Cancel <= 24h before startTime -> deposit remains SUCCESS
        Instant nearSlot = Instant.now().plus(3, ChronoUnit.HOURS).truncatedTo(ChronoUnit.MINUTES);
        Booking nearBooking = new Booking();
        nearBooking.setCode("BKG-NEAR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        nearBooking.setCustomerId(customer.user().getId());
        nearBooking.setCustomerName(customer.user().getFullName());
        nearBooking.setCustomerPhone(customer.user().getPhone());
        nearBooking.setPetId(pet.getId());
        nearBooking.setPetName(pet.getName());
        nearBooking.setPetSpecies(pet.getSpecies());
        nearBooking.setPetWeightKg(pet.getWeightKg());
        nearBooking.setService(service);
        nearBooking.setGroomerId(groomer.user().getId());
        nearBooking.setGroomerName(groomer.user().getFullName());
        nearBooking.setGroomerEmail(groomer.user().getEmail());
        nearBooking.setStartTime(nearSlot);
        nearBooking.setEndTime(nearSlot.plus(60, ChronoUnit.MINUTES));
        nearBooking.setStatus(BookingStatus.CONFIRMED);
        nearBooking.setTotalAmount(200_000L);
        nearBooking.setDepositAmount(60_000L);
        nearBooking.setHoldExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
        nearBooking = bookingRepository.saveAndFlush(nearBooking);
        Payment nearDeposit = saveBookingPayment(nearBooking, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, 60_000L, PaymentStatus.SUCCESS);

        mockMvc.perform(post("/api/v1/bookings/" + nearBooking.getCode() + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.payments[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.paidAmount").value(60_000));

        assertThat(paymentRepository.findById(nearDeposit.getId()).orElseThrow().getStatus()).isEqualTo(PaymentStatus.SUCCESS);
    }

    @Test
    void cancelConfirmedBookingOver24hWithRefundBankInfo_persistsAndAllowsUpdateWhileRefundPending() throws Exception {
        TestUser customer = createTestUser("bkg.rb.c@petcare.local", "Refund Customer", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser stranger = createTestUser("bkg.rb.s@petcare.local", "Stranger Customer", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser groomer = createTestUser("bkg.rb.g@petcare.local", "Refund Groomer", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser admin = createTestUser("bkg.rb.a@petcare.local", "Refund Admin", UserRole.ADMIN, UserStatus.ACTIVE);

        Pet pet = createPet(customer.user(), "Mochi", PetSpecies.DOG, new BigDecimal("6.50"));
        ServiceItem service = createServiceWithDogRules("Tam Spa Refund", 200_000L, 60);

        LocalDate farDate = LocalDate.now(VN_ZONE).plusDays(5);
        saveShift(groomer.user(), (short) farDate.getDayOfWeek().getValue(), LocalTime.of(8, 0), LocalTime.of(18, 0));
        Instant farSlot = farDate.atTime(14, 0).atZone(VN_ZONE).toInstant();

        Booking booking = createDirectBooking(
                "BKG-REFBANK-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(),
                customer.user(),
                pet,
                service,
                groomer.user(),
                farSlot,
                farSlot.plus(60, ChronoUnit.MINUTES),
                BookingStatus.CONFIRMED,
                200_000L,
                60_000L
        );
        Payment deposit = saveBookingPayment(booking, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, 60_000L, PaymentStatus.SUCCESS);

        mockMvc.perform(post("/api/v1/bookings/" + booking.getCode() + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bankCode", "970436",
                                "bankName", "Vietcombank",
                                "accountNumber", "0123456789",
                                "accountName", "le thi c"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.payments[0].status").value("REFUND_PENDING"))
                .andExpect(jsonPath("$.data.payments[0].refundBankInfo.bankCode").value("970436"))
                .andExpect(jsonPath("$.data.payments[0].refundBankInfo.bankName").value("Vietcombank"))
                .andExpect(jsonPath("$.data.payments[0].refundBankInfo.accountNumber").value("0123456789"))
                .andExpect(jsonPath("$.data.payments[0].refundBankInfo.accountName").value("LE THI C"))
                .andExpect(jsonPath("$.data.payments[0].refundBankInfo.submittedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.payments[0].refundedAt").isEmpty());

        Payment updated = paymentRepository.findById(deposit.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(PaymentStatus.REFUND_PENDING);
        assertThat(updated.getRefundBankCode()).isEqualTo("970436");
        assertThat(updated.getRefundAccountName()).isEqualTo("LE THI C");

        // Owner can update refund bank info on booking deposit while REFUND_PENDING; non-owner gets 403
        mockMvc.perform(put("/api/v1/payments/" + deposit.getId() + "/refund-bank-info")
                        .header(HttpHeaders.AUTHORIZATION, bearer(stranger))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bankCode", "970415",
                                "bankName", "VietinBank",
                                "accountNumber", "1122334455",
                                "accountName", "STRANGER"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/payments/" + deposit.getId() + "/refund-bank-info")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bankCode", "tcb",
                                "bankName", "Techcombank",
                                "accountNumber", "190333444555",
                                "accountName", "le thi c"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingCode").value(booking.getCode()))
                .andExpect(jsonPath("$.data.refundBankInfo.bankCode").value("TCB"))
                .andExpect(jsonPath("$.data.refundBankInfo.accountNumber").value("190333444555"))
                .andExpect(jsonPath("$.data.refundBankInfo.accountName").value("LE THI C"));

        // Admin receives both the initial booking deposit refund request alert and bank update alert
        mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].type").value("BOOKING"))
                .andExpect(jsonPath("$.data[0].title").value("Khách đã gửi STK hoàn tiền cọc Spa"))
                .andExpect(jsonPath("$.data[0].link").value("/admin/bookings?code=" + booking.getCode()))
                .andExpect(jsonPath("$.data[1].title").value("Yêu cầu hoàn tiền cọc lịch Spa"))
                .andExpect(jsonPath("$.data[1].link").value("/admin/bookings?code=" + booking.getCode()));
    }

    @Test
    void rescheduleCustomerBooking_succeedsOnFreeSlotIncludingSelfOverlap_andReturns409OnCollisionOrOutOfShift()
            throws Exception {
        TestUser customer = createTestUser("bkg.resched.c@petcare.local", "Resched Customer", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser groomer1 = createTestUser("bkg.resched.g1@petcare.local", "Resched G1", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser groomer2 = createTestUser("bkg.resched.g2@petcare.local", "Resched G2", UserRole.GROOMER, UserStatus.ACTIVE);
        Pet pet = createPet(customer.user(), "Miu", PetSpecies.CAT, new BigDecimal("4.50"));
        ServiceItem service = createServiceWithAllRule("Resched Spa", 300_000L, 60);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        short dow = (short) targetDate.getDayOfWeek().getValue();
        saveShift(groomer1.user(), dow, LocalTime.of(9, 0), LocalTime.of(17, 0));
        saveShift(groomer2.user(), dow, LocalTime.of(9, 0), LocalTime.of(17, 0));

        Instant slot10 = targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant();
        Instant slot12 = targetDate.atTime(12, 0).atZone(VN_ZONE).toInstant();

        MvcResult r1 = mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(pet.getId(), service.getId(), slot10, groomer1.user().getId(), null)))
                .andExpect(status().isCreated())
                .andReturn();
        String code1 = readDataCode(r1);

        // Second booking on groomer2 at 12:00
        mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(pet.getId(), service.getId(), slot12, groomer2.user().getId(), null)))
                .andExpect(status().isCreated());

        // Self-overlap reschedule on same groomer (10:00 -> 10:30, groomerId=null) -> 200 OK
        Instant slot1030 = targetDate.atTime(10, 30).atZone(VN_ZONE).toInstant();
        mockMvc.perform(post("/api/v1/bookings/" + code1 + "/reschedule")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("startTime", slot1030.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.startTime").value(slot1030.toString()))
                .andExpect(jsonPath("$.data.endTime").value(slot1030.plus(60, ChronoUnit.MINUTES).toString()))
                .andExpect(jsonPath("$.data.groomerId").value(groomer1.user().getId()));

        // Collision reschedule onto groomer2's 12:00 slot -> 409 SLOT_TAKEN
        mockMvc.perform(post("/api/v1/bookings/" + code1 + "/reschedule")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "startTime", slot12.toString(),
                                "groomerId", groomer2.user().getId()
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SLOT_TAKEN"));

        // Out-of-shift reschedule (18:00) -> 409 SLOT_TAKEN
        Instant outOfShift = targetDate.atTime(18, 0).atZone(VN_ZONE).toInstant();
        mockMvc.perform(post("/api/v1/bookings/" + code1 + "/reschedule")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("startTime", outOfShift.toString()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SLOT_TAKEN"));
    }

    @Test
    void adminAndStaffPortal_checkInNoShowAssignStartCompleteRevenueInvariantAndPetAccessPolicy()
            throws Exception {
        TestUser admin = createTestUser("bkg.ops.admin@petcare.local", "Ops Admin", UserRole.ADMIN, UserStatus.ACTIVE);
        TestUser sales = createTestUser("bkg.ops.sales@petcare.local", "Ops Sales", UserRole.SALES, UserStatus.ACTIVE);
        TestUser groomer1 = createTestUser("bkg.ops.g1@petcare.local", "Ops Groomer 1", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser groomer2 = createTestUser("bkg.ops.g2@petcare.local", "Ops Groomer 2", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser customer = createTestUser("bkg.ops.c@petcare.local", "Ops Customer", UserRole.CUSTOMER, UserStatus.ACTIVE);

        Pet bookedPet = createPet(customer.user(), "Lucky", PetSpecies.DOG, new BigDecimal("10.00"));
        Pet unbookedPet = createPet(customer.user(), "Stray", PetSpecies.DOG, new BigDecimal("6.00"));
        ServiceItem service = createServiceWithDogRules("Ops Spa", 500_000L, 60);

        LocalDate today = LocalDate.now(VN_ZONE);
        saveShift(groomer1.user(), (short) today.getDayOfWeek().getValue(), LocalTime.of(0, 0), LocalTime.of(23, 59));
        saveShift(groomer2.user(), (short) today.getDayOfWeek().getValue(), LocalTime.of(0, 0), LocalTime.of(23, 59));

        Instant todaySlot1 = Instant.now().plus(2, ChronoUnit.HOURS).truncatedTo(ChronoUnit.MINUTES);
        Instant todaySlot2 = Instant.now().plus(4, ChronoUnit.HOURS).truncatedTo(ChronoUnit.MINUTES);
        // Ensure both slots stay in today's VN date if test runs near 23:xx VN; fallback to plusDays(1) only if needed
        if (!todaySlot2.atZone(VN_ZONE).toLocalDate().equals(today)) {
            todaySlot1 = today.atTime(10, 0).atZone(VN_ZONE).toInstant();
            todaySlot2 = today.atTime(14, 0).atZone(VN_ZONE).toInstant();
        }

        Booking b1 = createDirectBooking("BKG-OPS-00000001", customer.user(), bookedPet, service, groomer1.user(),
                todaySlot1, todaySlot1.plus(60, ChronoUnit.MINUTES), BookingStatus.CONFIRMED, 500_000L, 150_000L);
        saveBookingPayment(b1, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, 150_000L, PaymentStatus.SUCCESS);

        Booking b2 = createDirectBooking("BKG-OPS-00000002", customer.user(), bookedPet, service, groomer2.user(),
                todaySlot2, todaySlot2.plus(60, ChronoUnit.MINUTES), BookingStatus.CONFIRMED, 500_000L, 150_000L);
        Payment b2Deposit = saveBookingPayment(b2, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, 150_000L, PaymentStatus.SUCCESS);

        // Collision booking on groomer2 at todaySlot1 to verify assign 23P01 -> 409 SLOT_TAKEN
        createDirectBooking("BKG-OPS-00000003", customer.user(), bookedPet, service, groomer2.user(),
                todaySlot1, todaySlot1.plus(60, ChronoUnit.MINUTES), BookingStatus.CONFIRMED, 500_000L, 150_000L);

        // 1. PetAccessPolicy: groomer1 assigned -> 200; groomer2 not assigned to unbookedPet -> 403;
        //    sales -> 200 for bookedPet, 403 for unbookedPet; groomer1 -> 403 for unbookedPet
        mockMvc.perform(get("/api/v1/pets/" + bookedPet.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Lucky"));

        mockMvc.perform(get("/api/v1/pets/" + unbookedPet.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer1)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/v1/pets/" + bookedPet.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(bookedPet.getId()));

        mockMvc.perform(get("/api/v1/pets/" + unbookedPet.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // 2. Admin list & RBAC
        mockMvc.perform(get("/api/v1/admin/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .param("q", "BKG-OPS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3));

        mockMvc.perform(get("/api/v1/admin/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer1)))
                .andExpect(status().isForbidden());

        // 3. Assign groomer: SALES -> 403; ADMIN collision -> 409 SLOT_TAKEN; ADMIN free -> 200
        mockMvc.perform(put("/api/v1/admin/bookings/" + b1.getCode() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("groomerId", groomer2.user().getId()))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/admin/bookings/" + b1.getCode() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("groomerId", groomer2.user().getId()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SLOT_TAKEN"));

        // ADMIN assigns b2 (todaySlot2) to free groomer1 -> 200 OK, then assigns back to groomer2
        mockMvc.perform(put("/api/v1/admin/bookings/" + b2.getCode() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("groomerId", groomer1.user().getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groomerId").value(groomer1.user().getId()));
        mockMvc.perform(put("/api/v1/admin/bookings/" + b2.getCode() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("groomerId", groomer2.user().getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groomerId").value(groomer2.user().getId()));

        mockMvc.perform(get("/api/v1/admin/bookings/" + b1.getCode())
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value(b1.getCode()));

        mockMvc.perform(get("/api/v1/staff/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer1))
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value(b1.getCode()));

        // 4. SALES status update: CONFIRMED -> CHECKED_IN and CONFIRMED -> NO_SHOW
        mockMvc.perform(put("/api/v1/admin/bookings/" + b1.getCode() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CHECKED_IN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CHECKED_IN"));

        mockMvc.perform(put("/api/v1/admin/bookings/" + b2.getCode() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "NO_SHOW"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("NO_SHOW"));
        assertThat(paymentRepository.findById(b2Deposit.getId()).orElseThrow().getStatus()).isEqualTo(PaymentStatus.SUCCESS);

        // 5. Staff portal: groomer1 sees only b1 on /staff/bookings/today
        mockMvc.perform(get("/api/v1/staff/bookings/today")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value(b1.getCode()));

        // Groomer2 cannot start b1 (not assigned) -> 403 FORBIDDEN
        mockMvc.perform(post("/api/v1/staff/bookings/" + b1.getCode() + "/start")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer2)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // Groomer1 starts b1 -> IN_PROGRESS
        mockMvc.perform(post("/api/v1/staff/bookings/" + b1.getCode() + "/start")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        // Groomer1 tries complete at 30% paid -> 409 CONFLICT
        mockMvc.perform(post("/api/v1/staff/bookings/" + b1.getCode() + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Record remaining 70% payment -> complete succeeds!
        saveBookingPayment(b1, PaymentType.BOOKING_BALANCE, PaymentProvider.CASH, 350_000L, PaymentStatus.SUCCESS);
        mockMvc.perform(post("/api/v1/staff/bookings/" + b1.getCode() + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.paidAmount").value(500_000))
                .andExpect(jsonPath("$.data.remainingAmount").value(0));
    }

    @Test
    void expireOverduePendingDeposits_marksBookingExpiredAndPaymentFailed_andFreesSlotForRebooking() throws Exception {
        TestUser customer = createTestUser("bkg.exp.c@petcare.local", "Exp Customer", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser groomer = createTestUser("bkg.exp.g@petcare.local", "Exp Groomer", UserRole.GROOMER, UserStatus.ACTIVE);
        Pet pet = createPet(customer.user(), "Bean", PetSpecies.DOG, new BigDecimal("5.00"));
        ServiceItem service = createServiceWithDogRules("Exp Spa", 180_000L, 60);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        saveShift(groomer.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));
        Instant slotStart = targetDate.atTime(11, 0).atZone(VN_ZONE).toInstant();

        Booking overdue = createDirectBooking("BKG-EXP-00000001", customer.user(), pet, service, groomer.user(),
                slotStart, slotStart.plus(60, ChronoUnit.MINUTES), BookingStatus.PENDING_DEPOSIT, 180_000L, 54_000L);
        overdue.setHoldExpiresAt(Instant.now().minus(5, ChronoUnit.MINUTES));
        overdue = bookingRepository.saveAndFlush(overdue);
        Payment pendingPayment = saveBookingPayment(overdue, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, 54_000L, PaymentStatus.PENDING);

        Booking secondOverdue = createDirectBooking("BKG-EXP-00000002", customer.user(), pet, service, groomer.user(),
                slotStart.plus(120, ChronoUnit.MINUTES), slotStart.plus(180, ChronoUnit.MINUTES),
                BookingStatus.PENDING_DEPOSIT, 180_000L, 54_000L);
        secondOverdue.setHoldExpiresAt(Instant.now().minus(10, ChronoUnit.MINUTES));
        secondOverdue = bookingRepository.saveAndFlush(secondOverdue);

        List<Booking> orderedCandidates = bookingRepository
                .findByStatusAndHoldExpiresAtBeforeOrderByIdAsc(BookingStatus.PENDING_DEPOSIT, Instant.now());
        assertThat(orderedCandidates).extracting(Booking::getId)
                .containsSubsequence(overdue.getId(), secondOverdue.getId());

        int expiredCount = bookingService.expireOverduePendingDeposits(Instant.now());
        assertThat(expiredCount).isGreaterThanOrEqualTo(2);

        assertThat(bookingRepository.findById(overdue.getId()).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.EXPIRED);
        assertThat(bookingRepository.findById(secondOverdue.getId()).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.EXPIRED);
        assertThat(paymentRepository.findById(pendingPayment.getId()).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.FAILED);

        // Slot is freed for rebooking!
        mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBookingJson(pet.getId(), service.getId(), slotStart, groomer.user().getId(), null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING_DEPOSIT"));
    }

    private String createBookingJson(Long petId, Long serviceId, Instant startTime, Long groomerId, String note)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("petId", petId);
        body.put("serviceId", serviceId);
        body.put("startTime", startTime.toString());
        if (groomerId != null) {
            body.put("groomerId", groomerId);
        }
        if (note != null) {
            body.put("note", note);
        }
        return objectMapper.writeValueAsString(body);
    }

    private String readDataCode(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("code").asText();
    }

    private ServiceItem createServiceWithDogRules(String name, long price, int durationMinutes) {
        ServiceItem service = new ServiceItem();
        service.setName(name);
        service.setType(ServiceType.SPA);
        service.setDescription("Integration test service");
        service.setActive(true);
        service = serviceItemRepository.save(service);
        createdServiceIds.add(service.getId());

        ServicePriceRule rule = new ServicePriceRule();
        rule.setService(service);
        rule.setSpecies(PriceRuleSpecies.DOG);
        rule.setMinWeightKg(new BigDecimal("0.00"));
        rule.setMaxWeightKg(new BigDecimal("50.00"));
        rule.setPrice(price);
        rule.setDurationMinutes(durationMinutes);
        servicePriceRuleRepository.save(rule);
        return service;
    }

    private ServiceItem createServiceWithAllRule(String name, long price, int durationMinutes) {
        ServiceItem service = new ServiceItem();
        service.setName(name);
        service.setType(ServiceType.SPA);
        service.setDescription("Integration test service");
        service.setActive(true);
        service = serviceItemRepository.save(service);
        createdServiceIds.add(service.getId());

        ServicePriceRule rule = new ServicePriceRule();
        rule.setService(service);
        rule.setSpecies(PriceRuleSpecies.ALL);
        rule.setMinWeightKg(new BigDecimal("0.00"));
        rule.setMaxWeightKg(new BigDecimal("100.00"));
        rule.setPrice(price);
        rule.setDurationMinutes(durationMinutes);
        servicePriceRuleRepository.save(rule);
        return service;
    }

    private StaffShift saveShift(User groomer, short dayOfWeek, LocalTime start, LocalTime end) {
        StaffShift shift = new StaffShift();
        shift.setStaffId(groomer.getId());
        shift.setDayOfWeek(dayOfWeek);
        shift.setStartTime(start);
        shift.setEndTime(end);
        return staffShiftRepository.save(shift);
    }

    private Booking createDirectBooking(
            String code,
            User customer,
            Pet pet,
            ServiceItem service,
            User groomer,
            Instant startTime,
            Instant endTime,
            BookingStatus status,
            long totalAmount,
            long depositAmount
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
        booking.setTotalAmount(totalAmount);
        booking.setDepositAmount(depositAmount);
        booking.setHoldExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
        return bookingRepository.saveAndFlush(booking);
    }

    private Payment saveBookingPayment(
            Booking booking,
            PaymentType type,
            PaymentProvider provider,
            long amount,
            PaymentStatus status
    ) {
        Payment payment = new Payment();
        payment.setBookingId(booking.getId());
        payment.setBookingCode(booking.getCode());
        payment.setUserId(booking.getCustomerId());
        payment.setPaymentType(type);
        payment.setProvider(provider);
        payment.setTxnRef("TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        payment.setAmount(amount);
        payment.setStatus(status);
        if (status == PaymentStatus.SUCCESS) {
            payment.setPaidAt(Instant.now());
        }
        return paymentRepository.saveAndFlush(payment);
    }

    private Pet createPet(User owner, String name, PetSpecies species, BigDecimal weightKg) {
        Pet pet = new Pet();
        pet.setOwner(owner);
        pet.setName(name);
        pet.setSpecies(species);
        pet.setWeightKg(weightKg);
        return petRepository.save(pet);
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

    private String bearer(TestUser user) {
        return "Bearer " + user.accessToken();
    }

    private String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private Object[] concat(Object[] first, Object[] second) {
        Object[] result = new Object[first.length + second.length];
        System.arraycopy(first, 0, result, 0, first.length);
        System.arraycopy(second, 0, result, first.length, second.length);
        return result;
    }

    private record TestUser(User user, String accessToken) {
    }
}
