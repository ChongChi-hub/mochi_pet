package com.petcare.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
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
import com.petcare.common.security.JwtService;
import com.petcare.payment.config.PayosProperties;
import com.petcare.payment.domain.Payment;
import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.payment.dto.PayosPaymentInfo;
import com.petcare.payment.dto.PayosPaymentLinkResult;
import com.petcare.payment.dto.PayosWebhookRequest;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.payment.service.PayosService;
import com.petcare.pet.domain.Pet;
import com.petcare.common.domain.PetSpecies;
import com.petcare.pet.repository.PetRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class BookingPaymentIntegrationTest extends AbstractIntegrationTest {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String PAYMENTS_ENDPOINT = "/api/v1/payments";
    private static final String ADMIN_BOOKINGS_ENDPOINT = "/api/v1/admin/bookings";
    private static final String STAFF_BOOKINGS_ENDPOINT = "/api/v1/staff/bookings";
    private static final String ADMIN_PAYMENTS_ENDPOINT = "/api/v1/admin/payments";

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
    private PayosProperties payosProperties;

    @MockitoSpyBean
    private PayosService payosService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdServiceIds = new ArrayList<>();

    @BeforeEach
    void stubPayosGatewayCalls() {
        doAnswer(invocation -> {
            long orderCode = invocation.getArgument(0);
            return new PayosPaymentLinkResult(
                    orderCode,
                    "pl-" + orderCode,
                    "https://pay.payos.vn/web/pl-" + orderCode,
                    "000201010212-" + orderCode,
                    "PENDING"
            );
        }).when(payosService).createPaymentLink(anyLong(), anyLong(), anyString());
    }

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
    void endToEndBookingPaymentFlow_depositPayosThenCashBalance_completesAt100PercentRevenue() throws Exception {
        TestUser customer = createTestUser("bkgpay.e2e.cust", UserRole.CUSTOMER);
        TestUser otherCustomer = createTestUser("bkgpay.e2e.other", UserRole.CUSTOMER);
        TestUser groomer = createTestUser("bkgpay.e2e.groomer", UserRole.GROOMER);
        TestUser sales = createTestUser("bkgpay.e2e.sales", UserRole.SALES);
        TestUser admin = createTestUser("bkgpay.e2e.admin", UserRole.ADMIN);

        Pet pet = createPet(customer.user(), "Mochi", PetSpecies.DOG, new BigDecimal("6.00"));
        ServiceItem service = createServiceWithDogRule("Spa Full Flow", 300_000L, 60);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(3);
        saveShift(groomer.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));
        Instant startTime = targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant();

        String bookingCode = createBookingViaApi(customer, pet.getId(), service.getId(), startTime, groomer.user().getId());

        // XOR validation on /payos/create: neither or both -> 400 VALIDATION_ERROR
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderCode", "ORD-123",
                                "bookingCode", bookingCode
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Non-owner customer -> 404, non-CUSTOMER -> 403
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherCustomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("bookingCode", bookingCode))))
                .andExpect(status().isNotFound());

        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("bookingCode", bookingCode))))
                .andExpect(status().isForbidden());

        // 1. Create PayOS 30% deposit payment (90,000 VND)
        MvcResult firstCreate = mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("bookingCode", bookingCode))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.checkoutUrl").isNotEmpty())
                .andExpect(jsonPath("$.data.qrCode").isNotEmpty())
                .andExpect(jsonPath("$.data.txnRef").isNotEmpty())
                .andExpect(jsonPath("$.data.payosOrderCode").isNumber())
                .andExpect(jsonPath("$.data.amount").value(90_000))
                .andExpect(jsonPath("$.data.orderCode").doesNotExist())
                .andExpect(jsonPath("$.data.bookingCode").value(bookingCode))
                .andReturn();

        JsonNode createData = readData(firstCreate);
        String firstTxnRef = createData.path("txnRef").asText();
        long firstPayosOrderCode = createData.path("payosOrderCode").asLong();

        // Failed deposit webhook marks payment FAILED but leaves booking PENDING_DEPOSIT so customer can retry
        PayosWebhookRequest failedDepositWebhook = signedWebhook("01", "cancelled", false,
                webhookData(firstPayosOrderCode, 90_000L, "24", "FT-DEP-FAIL"));
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(failedDepositWebhook)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(paymentRepository.findByTxnRef(firstTxnRef).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.FAILED);
        assertThat(bookingRepository.findByCode(bookingCode).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.PENDING_DEPOSIT);

        // Retry create deposit payment
        long depositPayosCode = createDepositPaymentOrderCode(customer, bookingCode);
        String depositTxnRef = String.valueOf(depositPayosCode);

        // GET /payments/{txnRef} allows owner, sales, admin and forbids stranger
        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/" + depositTxnRef)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingCode").value(bookingCode))
                .andExpect(jsonPath("$.data.paymentType").value("BOOKING_DEPOSIT"));
        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/" + depositTxnRef)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isOk());
        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/" + depositTxnRef)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk());
        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/" + depositTxnRef)
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherCustomer)))
                .andExpect(status().isForbidden());

        // 2. Return URL with PENDING PayOS status does NOT confirm booking
        doReturn(new PayosPaymentInfo(depositPayosCode, "pl-" + depositPayosCode, 90_000L, 0L, 90_000L, "PENDING"))
                .when(payosService).getPaymentLinkInfo(depositPayosCode);
        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/payos/return")
                        .param("orderCode", String.valueOf(depositPayosCode)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.success").value(false))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.bookingCode").value(bookingCode))
                .andExpect(jsonPath("$.data.orderCode").doesNotExist());

        assertThat(bookingRepository.findByCode(bookingCode).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.PENDING_DEPOSIT);

        // 3. Webhook confirms booking (CONFIRMED; duplicate -> Order already confirmed)
        PayosWebhookRequest depositSuccessWebhook = signedWebhook("00", "success", true,
                webhookData(depositPayosCode, 90_000L, "00", "FT-14600001"));
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(depositSuccessWebhook)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        Booking confirmed = bookingRepository.findByCode(bookingCode).orElseThrow();
        assertThat(confirmed.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        Payment depositPayment = paymentRepository.findByTxnRef(depositTxnRef).orElseThrow();
        assertThat(depositPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(depositPayment.getPaidAt()).isNotNull();

        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(depositSuccessWebhook)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order already confirmed"));

        // 4. CONFIRMED -> CHECKED_IN -> IN_PROGRESS
        mockMvc.perform(put(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CHECKED_IN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CHECKED_IN"));

        mockMvc.perform(post(STAFF_BOOKINGS_ENDPOINT + "/" + bookingCode + "/start")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        // 5. Complete fails 409 CONFLICT at 30%
        mockMvc.perform(post(STAFF_BOOKINGS_ENDPOINT + "/" + bookingCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isConflict());

        // 6. Groomer cannot collect payment directly at service bay -> 403 FORBIDDEN (must pay SALES at counter)
        mockMvc.perform(post(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"CASH\"}"))
                .andExpect(status().isForbidden());

        // 7. Counter CASH 70% balance payment (210,000 VND) collected by SALES at desk
        mockMvc.perform(post(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"CASH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.paymentUrl").doesNotExist())
                .andExpect(jsonPath("$.data.qrCode").doesNotExist())
                .andExpect(jsonPath("$.data.payment.paymentType").value("BOOKING_BALANCE"))
                .andExpect(jsonPath("$.data.payment.provider").value("CASH"))
                .andExpect(jsonPath("$.data.payment.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.payment.amount").value(210_000))
                .andExpect(jsonPath("$.data.payment.bookingCode").value(bookingCode));

        // 7. Complete succeeds at 100% revenue
        mockMvc.perform(post(STAFF_BOOKINGS_ENDPOINT + "/" + bookingCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.paidAmount").value(300_000))
                .andExpect(jsonPath("$.data.remainingAmount").value(0));

        assertThat(paymentRepository.sumSuccessfulAmountByBookingId(confirmed.getId())).isEqualTo(300_000L);

        // Balance payment when already COMPLETED/fully paid -> 409 CONFLICT
        mockMvc.perform(post(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"CASH\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void balancePayment_payosFlow_settlesViaWebhookAndAllowsCompletion() throws Exception {
        TestUser customer = createTestUser("bkgpay.pos.cust", UserRole.CUSTOMER);
        TestUser groomer = createTestUser("bkgpay.pos.groomer", UserRole.GROOMER);
        TestUser sales = createTestUser("bkgpay.pos.sales", UserRole.SALES);

        Pet pet = createPet(customer.user(), "Bong", PetSpecies.DOG, new BigDecimal("8.00"));
        ServiceItem service = createServiceWithDogRule("Grooming PayOS Balance", 400_000L, 60);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        saveShift(groomer.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));
        Instant startTime = targetDate.atTime(14, 0).atZone(VN_ZONE).toInstant();

        String bookingCode = createBookingViaApi(customer, pet.getId(), service.getId(), startTime, groomer.user().getId());
        long depositPayosCode = createDepositPaymentOrderCode(customer, bookingCode);

        // Settle 30% deposit (120,000) via webhook
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signedWebhook(
                                "00", "success", true,
                                webhookData(depositPayosCode, 120_000L, "00", "FT-DEP-POS")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(put(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CHECKED_IN\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post(STAFF_BOOKINGS_ENDPOINT + "/" + bookingCode + "/start")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isOk());

        // Create PAYOS 70% balance payment (280,000)
        MvcResult firstBalance = mockMvc.perform(post(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"PAYOS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentUrl").isNotEmpty())
                .andExpect(jsonPath("$.data.qrCode").isNotEmpty())
                .andExpect(jsonPath("$.data.payment.paymentType").value("BOOKING_BALANCE"))
                .andExpect(jsonPath("$.data.payment.provider").value("PAYOS"))
                .andExpect(jsonPath("$.data.payment.status").value("PENDING"))
                .andExpect(jsonPath("$.data.payment.amount").value(280_000))
                .andReturn();

        JsonNode firstBalanceData = readData(firstBalance);
        String firstBalanceTxnRef = firstBalanceData.path("payment").path("txnRef").asText();
        assertThat(firstBalanceData.path("paymentUrl").asText())
                .isEqualTo("https://pay.payos.vn/web/pl-" + firstBalanceTxnRef);

        // Still 409 before balance webhook confirms
        mockMvc.perform(post(STAFF_BOOKINGS_ENDPOINT + "/" + bookingCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isConflict());

        // Creating second PAYOS balance marks first PENDING balance FAILED
        MvcResult secondBalance = mockMvc.perform(post(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"PAYOS\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String failedBalanceTxnRef = readData(secondBalance).path("payment").path("txnRef").asText();
        assertThat(paymentRepository.findByTxnRef(firstBalanceTxnRef).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.FAILED);

        // Failed balance webhook marks payment FAILED while keeping booking IN_PROGRESS for retry
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signedWebhook(
                                "01", "cancelled", false,
                                webhookData(Long.parseLong(failedBalanceTxnRef), 280_000L, "24", "FT-BAL-FAIL")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        assertThat(paymentRepository.findByTxnRef(failedBalanceTxnRef).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.FAILED);
        assertThat(bookingRepository.findByCode(bookingCode).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.IN_PROGRESS);

        // Third balance attempt succeeds via webhook -> complete succeeds
        MvcResult thirdBalance = mockMvc.perform(post(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"PAYOS\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String balanceTxnRef = readData(thirdBalance).path("payment").path("txnRef").asText();

        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signedWebhook(
                                "00", "success", true,
                                webhookData(Long.parseLong(balanceTxnRef), 280_000L, "00", "FT-BAL-OK")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        Booking booking = bookingRepository.findByCode(bookingCode).orElseThrow();
        assertThat(paymentRepository.sumSuccessfulAmountByBookingId(booking.getId())).isEqualTo(400_000L);

        mockMvc.perform(post(STAFF_BOOKINGS_ENDPOINT + "/" + bookingCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.paidAmount").value(400_000));
    }

    @Test
    void balancePayment_enforcesRbacRejectsCodAndInvalidBookingStatus() throws Exception {
        TestUser customer = createTestUser("bkgpay.rbac.cust", UserRole.CUSTOMER);
        TestUser groomer = createTestUser("bkgpay.rbac.groomer", UserRole.GROOMER);
        TestUser admin = createTestUser("bkgpay.rbac.admin", UserRole.ADMIN);

        Pet pet = createPet(customer.user(), "Lu", PetSpecies.DOG, new BigDecimal("5.00"));
        ServiceItem service = createServiceWithDogRule("RBAC Spa", 200_000L, 60);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        saveShift(groomer.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));
        Instant startTime = targetDate.atTime(11, 0).atZone(VN_ZONE).toInstant();

        String bookingCode = createBookingViaApi(customer, pet.getId(), service.getId(), startTime, groomer.user().getId());

        // CUSTOMER forbidden -> 403
        mockMvc.perform(post(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"CASH\"}"))
                .andExpect(status().isForbidden());

        // PENDING_DEPOSIT -> 409 CONFLICT
        mockMvc.perform(post(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"CASH\"}"))
                .andExpect(status().isConflict());

        // Confirm booking via deposit webhook, then test invalid COD and null provider
        long depositPayosCode = createDepositPaymentOrderCode(customer, bookingCode);
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signedWebhook(
                                "00", "success", true,
                                webhookData(depositPayosCode, 60_000L, "00", "FT-RBAC-DEP")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"COD\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post(ADMIN_BOOKINGS_ENDPOINT + "/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void lateDepositWebhook_forExpiredBooking_doesNotResurrectAndMarksPaymentFailed() throws Exception {
        TestUser customer = createTestUser("bkgpay.exp.cust", UserRole.CUSTOMER);
        TestUser groomer = createTestUser("bkgpay.exp.groomer", UserRole.GROOMER);

        Pet pet = createPet(customer.user(), "Bean", PetSpecies.DOG, new BigDecimal("5.00"));
        ServiceItem service = createServiceWithDogRule("Expiry Spa", 200_000L, 60);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        saveShift(groomer.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));
        Instant startTime = targetDate.atTime(15, 0).atZone(VN_ZONE).toInstant();

        // Expired hold -> /payos/create rejects with 409 CONFLICT
        Booking overdueBooking = createDirectBooking(
                "BKG-EXP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                customer.user(),
                pet,
                service,
                groomer.user(),
                startTime,
                startTime.plus(60, ChronoUnit.MINUTES),
                BookingStatus.PENDING_DEPOSIT,
                200_000L,
                60_000L,
                Instant.now().minus(5, ChronoUnit.MINUTES)
        );

        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("bookingCode", overdueBooking.getCode()))))
                .andExpect(status().isConflict());

        // Booking transitioned to EXPIRED while a PENDING deposit payment still exists -> late webhook fails payment
        overdueBooking.setStatus(BookingStatus.EXPIRED);
        bookingRepository.saveAndFlush(overdueBooking);
        long lateOrderCode = 179999999900001L;
        String txnRef = String.valueOf(lateOrderCode);
        Payment pendingDeposit = new Payment();
        pendingDeposit.setBookingId(overdueBooking.getId());
        pendingDeposit.setBookingCode(overdueBooking.getCode());
        pendingDeposit.setUserId(overdueBooking.getCustomerId());
        pendingDeposit.setPaymentType(PaymentType.BOOKING_DEPOSIT);
        pendingDeposit.setProvider(PaymentProvider.PAYOS);
        pendingDeposit.setTxnRef(txnRef);
        pendingDeposit.setAmount(60_000L);
        pendingDeposit.setStatus(PaymentStatus.PENDING);
        paymentRepository.saveAndFlush(pendingDeposit);

        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signedWebhook(
                                "00", "success", true,
                                webhookData(lateOrderCode, 60_000L, "00", "FT-LATE")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order already confirmed"));

        assertThat(bookingRepository.findById(overdueBooking.getId()).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.EXPIRED);
        assertThat(paymentRepository.findByTxnRef(txnRef).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void confirmedCancelOver24h_setsRefundPendingAndOnlyAdminCanConfirmRefund() throws Exception {
        TestUser customer = createTestUser("bkgpay.ref.cust", UserRole.CUSTOMER);
        TestUser groomer = createTestUser("bkgpay.ref.groomer", UserRole.GROOMER);
        TestUser sales = createTestUser("bkgpay.ref.sales", UserRole.SALES);
        TestUser admin = createTestUser("bkgpay.ref.admin", UserRole.ADMIN);

        Pet pet = createPet(customer.user(), "Kem", PetSpecies.DOG, new BigDecimal("7.00"));
        ServiceItem service = createServiceWithDogRule("Refund Spa", 300_000L, 60);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(5);
        saveShift(groomer.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));
        Instant startTime = targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant();

        String bookingCode = createBookingViaApi(customer, pet.getId(), service.getId(), startTime, groomer.user().getId());
        long depositPayosCode = createDepositPaymentOrderCode(customer, bookingCode);
        String depositTxnRef = String.valueOf(depositPayosCode);

        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signedWebhook(
                                "00", "success", true,
                                webhookData(depositPayosCode, 90_000L, "00", "FT-REF-DEP")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/v1/bookings/" + bookingCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        Payment refundPending = paymentRepository.findByTxnRef(depositTxnRef).orElseThrow();
        assertThat(refundPending.getStatus()).isEqualTo(PaymentStatus.REFUND_PENDING);

        // SALES and GROOMER forbidden -> 403
        mockMvc.perform(post(ADMIN_PAYMENTS_ENDPOINT + "/" + refundPending.getId() + "/refund")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post(ADMIN_PAYMENTS_ENDPOINT + "/" + refundPending.getId() + "/refund")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isForbidden());

        // ADMIN confirms refund -> REFUNDED
        mockMvc.perform(post(ADMIN_PAYMENTS_ENDPOINT + "/" + refundPending.getId() + "/refund")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(refundPending.getId()))
                .andExpect(jsonPath("$.data.bookingCode").value(bookingCode))
                .andExpect(jsonPath("$.data.status").value("REFUNDED"));

        assertThat(paymentRepository.findById(refundPending.getId()).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.REFUNDED);

        // Duplicate refund confirm -> 409
        mockMvc.perform(post(ADMIN_PAYMENTS_ENDPOINT + "/" + refundPending.getId() + "/refund")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isConflict());
    }

    private String createBookingViaApi(
            TestUser customer,
            Long petId,
            Long serviceId,
            Instant startTime,
            Long groomerId
    ) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "petId", petId,
                                "serviceId", serviceId,
                                "startTime", startTime.toString(),
                                "groomerId", groomerId
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return readData(result).path("code").asText();
    }

    private long createDepositPaymentOrderCode(TestUser customer, String bookingCode) throws Exception {
        MvcResult result = mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("bookingCode", bookingCode))))
                .andExpect(status().isCreated())
                .andReturn();
        return readData(result).path("payosOrderCode").asLong();
    }

    private Map<String, Object> webhookData(long orderCode, long amount, String code, String reference) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderCode", orderCode);
        data.put("amount", amount);
        data.put("description", "MochiPet test");
        data.put("accountNumber", "12345678");
        data.put("reference", reference);
        data.put("transactionDateTime", "2026-12-21 10:00:00");
        data.put("currency", "VND");
        data.put("paymentLinkId", "pl-" + orderCode);
        data.put("code", code);
        data.put("desc", "00".equals(code) ? "success" : "cancelled");
        return data;
    }

    private PayosWebhookRequest signedWebhook(String code, String desc, boolean success, Map<String, Object> data)
            throws Exception {
        TreeMap<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            Object val = entry.getValue();
            sorted.put(entry.getKey(), val == null ? "" : String.valueOf(val));
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sorted.entrySet()) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(payosProperties.getChecksumKey().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(sb.toString().getBytes(StandardCharsets.UTF_8)));
        return new PayosWebhookRequest(code, desc, success, data, signature);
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
            long depositAmount,
            Instant holdExpiresAt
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
        booking.setHoldExpiresAt(holdExpiresAt);
        return bookingRepository.saveAndFlush(booking);
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private ServiceItem createServiceWithDogRule(String name, long price, int durationMinutes) {
        ServiceItem service = new ServiceItem();
        service.setName(name);
        service.setType(ServiceType.SPA);
        service.setDescription("Booking payment integration test service");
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

    private StaffShift saveShift(User groomer, short dayOfWeek, LocalTime start, LocalTime end) {
        StaffShift shift = new StaffShift();
        shift.setStaffId(groomer.getId());
        shift.setDayOfWeek(dayOfWeek);
        shift.setStartTime(start);
        shift.setEndTime(end);
        return staffShiftRepository.save(shift);
    }

    private Pet createPet(User owner, String name, PetSpecies species, BigDecimal weightKg) {
        Pet pet = new Pet();
        pet.setOwner(owner);
        pet.setName(name);
        pet.setSpecies(species);
        pet.setWeightKg(weightKg);
        return petRepository.save(pet);
    }

    private TestUser createTestUser(String prefix, UserRole role) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = new User();
        user.setEmail(prefix + "." + suffix + "@petcare.local");
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        user.setFullName("Test " + prefix);
        user.setPhone("0901234567");
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        return new TestUser(saved, jwtService.generateAccessToken(saved));
    }

    private String bearer(TestUser user) {
        return "Bearer " + user.accessToken();
    }

    private static String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private static Object[] concat(Object[] first, Object[] second) {
        Object[] result = new Object[first.length + second.length];
        System.arraycopy(first, 0, result, 0, first.length);
        System.arraycopy(second, 0, result, first.length, second.length);
        return result;
    }

    private record TestUser(User user, String accessToken) {
    }
}
