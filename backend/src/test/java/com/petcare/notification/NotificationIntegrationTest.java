package com.petcare.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import com.petcare.booking.service.BookingService;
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
import com.petcare.notification.domain.Notification;
import com.petcare.common.domain.NotificationType;
import com.petcare.notification.repository.NotificationRepository;
import com.petcare.order.service.OrderService;
import com.petcare.payment.config.PayosProperties;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class NotificationIntegrationTest extends AbstractIntegrationTest {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private ServiceItemRepository serviceItemRepository;

    @Autowired
    private ServicePriceRuleRepository servicePriceRuleRepository;

    @Autowired
    private StaffShiftRepository staffShiftRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private PayosProperties payosProperties;

    @MockitoSpyBean
    private PayosService payosService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();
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
            jdbcTemplate.update("DELETE FROM notifications WHERE user_id IN (" + placeholders + ")", args);
            jdbcTemplate.update(
                    "DELETE FROM payments WHERE order_id IN (SELECT id FROM orders WHERE user_id IN (" + placeholders + "))",
                    args
            );
            jdbcTemplate.update(
                    "DELETE FROM payments WHERE booking_id IN (SELECT id FROM bookings WHERE customer_id IN ("
                            + placeholders + ") OR groomer_id IN (" + placeholders + "))",
                    concat(args, args)
            );
            jdbcTemplate.update(
                    "DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE user_id IN (" + placeholders + "))",
                    args
            );
            jdbcTemplate.update("DELETE FROM orders WHERE user_id IN (" + placeholders + ")", args);
            jdbcTemplate.update(
                    "DELETE FROM cart_items WHERE cart_id IN (SELECT id FROM carts WHERE user_id IN (" + placeholders + "))",
                    args
            );
            jdbcTemplate.update("DELETE FROM carts WHERE user_id IN (" + placeholders + ")", args);
            jdbcTemplate.update(
                    "DELETE FROM bookings WHERE customer_id IN (" + placeholders + ") OR groomer_id IN (" + placeholders + ")",
                    concat(args, args)
            );
            jdbcTemplate.update("DELETE FROM pets WHERE owner_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM staff_shifts WHERE staff_id IN (" + placeholders + ")", args);
        }
        if (!createdProductIds.isEmpty()) {
            String placeholders = placeholders(createdProductIds.size());
            Object[] args = createdProductIds.toArray();
            jdbcTemplate.update(
                    "DELETE FROM inventory_movements WHERE variant_id IN (SELECT id FROM product_variants WHERE product_id IN ("
                            + placeholders + "))",
                    args
            );
            jdbcTemplate.update("DELETE FROM product_variants WHERE product_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM products WHERE id IN (" + placeholders + ")", args);
            createdProductIds.clear();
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
    void orderLifecycle_createsVietnameseOrderNotificationsOnCheckoutStatusAndCancel() throws Exception {
        TestUser customer = createTestUser("notif.order.cust", UserRole.CUSTOMER);
        TestUser admin = createTestUser("notif.order.admin", UserRole.ADMIN);
        Product product = createTestProduct("Mochi Pate");
        ProductVariant variant = createVariant(product, "Lon 400g", 85_000L, 10);

        addCartItem(customer, variant.getId(), 1);
        String codOrderCode = checkout(customer, "COD");

        mockMvc.perform(put("/api/v1/admin/orders/" + codOrderCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "PROCESSING"))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/admin/orders/" + codOrderCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "READY_FOR_SHIPPING"))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/admin/orders/" + codOrderCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "SHIPPING"))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/admin/orders/" + codOrderCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isOk());

        addCartItem(customer, variant.getId(), 1);
        String payosOrderCode = checkout(customer, "PAYOS");

        mockMvc.perform(post("/api/v1/orders/" + payosOrderCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk());

        List<Notification> notifications = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(customer.user().getId(), PageRequest.of(0, 20))
                .getContent();

        assertThat(notifications).hasSize(7);
        assertThat(notifications).allSatisfy(notification -> {
            assertThat(notification.getType()).isEqualTo(NotificationType.ORDER);
            assertThat(notification.isRead()).isFalse();
            assertThat(notification.getTitle()).isNotBlank();
            assertThat(notification.getContent()).isNotBlank();
            assertThat(notification.getLink()).startsWith("/orders/");
        });
        assertThat(notifications.stream().map(Notification::getLink).toList())
                .contains("/orders/" + codOrderCode, "/orders/" + payosOrderCode);
    }

    @Test
    void bookingLifecycle_createsVietnameseBookingNotificationsOnCreateDepositIpnCheckInStartCompleteAndCancel()
            throws Exception {
        TestUser customer = createTestUser("notif.bkg.cust", UserRole.CUSTOMER);
        TestUser groomer = createTestUser("notif.bkg.groomer", UserRole.GROOMER);
        TestUser admin = createTestUser("notif.bkg.admin", UserRole.ADMIN);

        Pet pet = createPet(customer.user(), "Mochi", PetSpecies.DOG, new BigDecimal("6.00"));
        ServiceItem service = createServiceWithDogRule("Spa Noel Mochi Pet", 300_000L, 60);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        saveShift(groomer.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));

        Instant slot1 = targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant();
        String bookingCode = createBookingViaApi(customer, pet.getId(), service.getId(), slot1, groomer.user().getId());

        long payosOrderCode = readData(mockMvc.perform(post("/api/v1/payments/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("bookingCode", bookingCode))))
                .andExpect(status().isCreated())
                .andReturn()).path("payosOrderCode").asLong();

        PayosWebhookRequest depositWebhook = signedWebhook("00", "success", true, Map.of(
                "orderCode", payosOrderCode,
                "amount", 90_000L,
                "code", "00",
                "desc", "success"
        ));
        mockMvc.perform(post("/api/v1/payments/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(depositWebhook)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(put("/api/v1/admin/bookings/" + bookingCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CHECKED_IN"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/start")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/admin/bookings/" + bookingCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("provider", "CASH"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer)))
                .andExpect(status().isOk());

        Instant slot2 = targetDate.atTime(12, 0).atZone(VN_ZONE).toInstant();
        String cancelledCode = createBookingViaApi(customer, pet.getId(), service.getId(), slot2, groomer.user().getId());
        mockMvc.perform(post("/api/v1/bookings/" + cancelledCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk());

        List<Notification> notifications = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(customer.user().getId(), PageRequest.of(0, 20))
                .getContent();

        // bookingCode: create + deposit IPN + check-in + start + cash balance + complete (6)
        // cancelledCode: create + cancel (2) -> total 8
        assertThat(notifications).hasSize(8);
        assertThat(notifications).allSatisfy(notification -> {
            assertThat(notification.getType()).isEqualTo(NotificationType.BOOKING);
            assertThat(notification.isRead()).isFalse();
            assertThat(notification.getLink()).startsWith("/bookings/");
        });
    }

    @Test
    void endpoints_supportPaginationUnreadFilterMarkReadMarkAllReadAndEnforceAuthOwnership() throws Exception {
        TestUser customerA = createTestUser("notif.api.a", UserRole.CUSTOMER);
        TestUser customerB = createTestUser("notif.api.b", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Treat");
        ProductVariant variant = createVariant(product, "Gói 100g", 55_000L, 10);

        // Create 3 notifications for customerA via 3 COD orders
        for (int i = 0; i < 3; i++) {
            addCartItem(customerA, variant.getId(), 1);
            checkout(customerA, "COD");
        }

        // Unauthenticated requests -> 401 UNAUTHORIZED
        mockMvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/notifications/unread-count")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/notifications/1/read")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/notifications/read-all")).andExpect(status().isUnauthorized());

        // Paginated list
        MvcResult pageResult = mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.meta.page").value(0))
                .andExpect(jsonPath("$.meta.size").value(2))
                .andExpect(jsonPath("$.meta.total").value(3))
                .andReturn();

        long firstNotifId = readData(pageResult).get(0).path("id").asLong();

        // Unread count = 3
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(3));

        // Ownership isolation: customerB cannot mark customerA's notification -> 404
        mockMvc.perform(put("/api/v1/notifications/" + firstNotifId + "/read")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Mark one read
        mockMvc.perform(put("/api/v1/notifications/" + firstNotifId + "/read")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(firstNotifId))
                .andExpect(jsonPath("$.data.read").value(true));

        // Unread count = 2, unreadOnly=true returns 2
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(2));

        mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .param("unreadOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.meta.total").value(2));

        // Mark all read -> unreadCount = 0
        mockMvc.perform(put("/api/v1/notifications/read-all")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(0));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(0));
    }

    @Test
    void rollbackIntegrity_failedCheckoutAndSlotTakenBookingCreateZeroNotifications() throws Exception {
        TestUser customerA = createTestUser("notif.rb.a", UserRole.CUSTOMER);
        TestUser customerB = createTestUser("notif.rb.b", UserRole.CUSTOMER);
        TestUser groomer = createTestUser("notif.rb.groomer", UserRole.GROOMER);

        // 1. Failed checkout (OUT_OF_STOCK) creates 0 notifications
        Product product = createTestProduct("Mochi Limited Stock");
        ProductVariant variant = createVariant(product, "Hộp 1", 100_000L, 1);
        addCartItem(customerA, variant.getId(), 1);
        // Reduce stock to 0 directly so checkout fails during atomic decrement
        jdbcTemplate.update("UPDATE product_variants SET stock_qty = 0 WHERE id = ?", variant.getId());

        mockMvc.perform(post("/api/v1/orders/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Nguyen Van A",
                                "receiverPhone", "0901234567",
                                "shippingAddress", "123 Le Loi, Q1, TP.HCM",
                                "paymentMethod", "COD"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("OUT_OF_STOCK"));

        assertThat(notificationRepository.countByUserIdAndIsReadFalse(customerA.user().getId())).isZero();

        // 2. Failed booking (SLOT_TAKEN) creates 0 notifications for customerB
        Pet petA = createPet(customerA.user(), "Mochi A", PetSpecies.DOG, new BigDecimal("5.00"));
        Pet petB = createPet(customerB.user(), "Mochi B", PetSpecies.DOG, new BigDecimal("5.00"));
        ServiceItem service = createServiceWithDogRule("Spa Rollback", 250_000L, 60);

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        saveShift(groomer.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));
        Instant slot = targetDate.atTime(14, 0).atZone(VN_ZONE).toInstant();

        createBookingViaApi(customerA, petA.getId(), service.getId(), slot, groomer.user().getId());

        mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "petId", petB.getId(),
                                "serviceId", service.getId(),
                                "startTime", slot.toString(),
                                "groomerId", groomer.user().getId()
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SLOT_TAKEN"));

        assertThat(notificationRepository.countByUserIdAndIsReadFalse(customerB.user().getId())).isZero();
    }

    @Test
    void paymentIpnRefundExpiryRescheduleAssignAndNoShow_emitExpectedNotifications() throws Exception {
        TestUser customer = createTestUser("notif.extra.cust", UserRole.CUSTOMER);
        TestUser groomer1 = createTestUser("notif.extra.g1", UserRole.GROOMER);
        TestUser groomer2 = createTestUser("notif.extra.g2", UserRole.GROOMER);
        TestUser admin = createTestUser("notif.extra.admin", UserRole.ADMIN);

        Product product = createTestProduct("Mochi Toy");
        ProductVariant variant = createVariant(product, "Size M", 200_000L, 10);

        // 1. Order PayOS webhook success -> cancel -> confirmRefund
        addCartItem(customer, variant.getId(), 1);
        String paidOrderCode = checkout(customer, "PAYOS");
        long orderPayosCode = readData(mockMvc.perform(post("/api/v1/payments/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", paidOrderCode))))
                .andExpect(status().isCreated())
                .andReturn()).path("payosOrderCode").asLong();
        String orderTxnRef = String.valueOf(orderPayosCode);

        long orderTotal = 230_000L; // 200k + 30k shipping
        mockMvc.perform(post("/api/v1/payments/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signedWebhook("00", "success", true, Map.of(
                                "orderCode", orderPayosCode,
                                "amount", orderTotal,
                                "code", "00",
                                "desc", "success"
                        )))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/v1/orders/" + paidOrderCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk());

        long orderPaymentId = paymentRepository.findByTxnRef(orderTxnRef).orElseThrow().getId();
        mockMvc.perform(post("/api/v1/admin/payments/" + orderPaymentId + "/refund")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk());

        // 2. Order PayOS webhook fail & overdue PayOS order expiry
        addCartItem(customer, variant.getId(), 1);
        String failedOrderCode = checkout(customer, "PAYOS");
        long failPayosCode = readData(mockMvc.perform(post("/api/v1/payments/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", failedOrderCode))))
                .andExpect(status().isCreated())
                .andReturn()).path("payosOrderCode").asLong();
        mockMvc.perform(post("/api/v1/payments/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signedWebhook("01", "cancelled", false, Map.of(
                                "orderCode", failPayosCode,
                                "amount", orderTotal,
                                "code", "24",
                                "desc", "cancelled"
                        )))))
                .andExpect(status().isOk());

        addCartItem(customer, variant.getId(), 1);
        checkout(customer, "PAYOS");
        assertThat(orderService.expireOverduePendingPayosOrders(Instant.now().plus(1, ChronoUnit.DAYS))).isGreaterThanOrEqualTo(1);

        List<Notification> orderNotifications = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(customer.user().getId(), PageRequest.of(0, 30))
                .getContent();
        // paidOrder: checkout + webhook 00 + cancel + refund (4)
        // failedOrder: checkout + webhook fail (2)
        // expiredOrder: checkout + expire (2) => 8 ORDER notifications
        assertThat(orderNotifications).hasSize(8);
        assertThat(orderNotifications.stream().map(Notification::getTitle).toList())
                .contains("Thanh toán đơn hàng thành công", "Hoàn tiền đơn hàng thành công",
                        "Thanh toán đơn hàng thất bại", "Đơn hàng hết hạn thanh toán");

        // 3. Booking reschedule, assign groomer, NO_SHOW, PayOS balance webhook, and expiry
        Pet pet = createPet(customer.user(), "Mochi Extra", PetSpecies.DOG, new BigDecimal("6.00"));
        ServiceItem service = createServiceWithDogRule("Spa Extra", 300_000L, 60);
        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(3);
        saveShift(groomer1.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));
        saveShift(groomer2.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));

        Instant slot1 = targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant();
        Instant slot2 = targetDate.atTime(11, 0).atZone(VN_ZONE).toInstant();
        String bkgCode = createBookingViaApi(customer, pet.getId(), service.getId(), slot1, groomer1.user().getId());

        // Deposit webhook 00
        long depPayosCode = readData(mockMvc.perform(post("/api/v1/payments/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("bookingCode", bkgCode))))
                .andExpect(status().isCreated())
                .andReturn()).path("payosOrderCode").asLong();
        mockMvc.perform(post("/api/v1/payments/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signedWebhook("00", "success", true, Map.of(
                                "orderCode", depPayosCode,
                                "amount", 90_000L,
                                "code", "00",
                                "desc", "success"
                        )))))
                .andExpect(status().isOk());

        // Reschedule + Assign + Balance PayOS webhook 00 + NO_SHOW
        mockMvc.perform(post("/api/v1/bookings/" + bkgCode + "/reschedule")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("startTime", slot2.toString()))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/admin/bookings/" + bkgCode + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("groomerId", groomer2.user().getId()))))
                .andExpect(status().isOk());

        String balTxnRef = readData(mockMvc.perform(post("/api/v1/admin/bookings/" + bkgCode + "/balance-payment")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("provider", "PAYOS"))))
                .andExpect(status().isOk())
                .andReturn()).path("payment").path("txnRef").asText();
        mockMvc.perform(post("/api/v1/payments/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signedWebhook("00", "success", true, Map.of(
                                "orderCode", Long.parseLong(balTxnRef),
                                "amount", 210_000L,
                                "code", "00",
                                "desc", "success"
                        )))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/admin/bookings/" + bkgCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "NO_SHOW"))))
                .andExpect(status().isOk());

        // Overdue deposit booking expiry
        Instant slot3 = targetDate.atTime(14, 0).atZone(VN_ZONE).toInstant();
        createBookingViaApi(customer, pet.getId(), service.getId(), slot3, groomer1.user().getId());
        assertThat(bookingService.expireOverduePendingDeposits(Instant.now().plus(1, ChronoUnit.HOURS))).isGreaterThanOrEqualTo(1);

        List<Notification> allNotifications = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(customer.user().getId(), PageRequest.of(0, 30))
                .getContent();
        // 8 ORDER + (create + deposit IPN + reschedule + assign + balance IPN + no_show + create2 + expire2 = 8 BOOKING) = 16
        assertThat(allNotifications).hasSize(16);
        assertThat(allNotifications.stream().map(Notification::getTitle).toList())
                .contains("Đổi lịch hẹn thành công", "Cập nhật nhân viên chăm sóc",
                        "Thanh toán phần còn lại thành công", "Lịch hẹn đánh dấu vắng mặt",
                        "Lịch hẹn hết hạn giữ chỗ");
    }

    private void addCartItem(TestUser user, Long variantId, int quantity) throws Exception {
        mockMvc.perform(post("/api/v1/cart/items")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", variantId,
                                "quantity", quantity
                        ))))
                .andExpect(status().isOk());
    }

    private String checkout(TestUser user, String paymentMethod) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Nguyen Van A",
                                "receiverPhone", "0901234567",
                                "shippingAddress", "123 Le Loi, Q1, TP.HCM",
                                "paymentMethod", paymentMethod
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return readData(result).path("code").asText();
    }

    private String createBookingViaApi(TestUser customer, Long petId, Long serviceId, Instant startTime, Long groomerId)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("petId", petId);
        body.put("serviceId", serviceId);
        body.put("startTime", startTime.toString());
        body.put("groomerId", groomerId);
        MvcResult result = mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return readData(result).path("code").asText();
    }

    private Product createTestProduct(String name) {
        Category category = categoryRepository.findAll().stream().findFirst().orElseThrow();
        Product product = new Product();
        product.setCategory(category);
        product.setName(name);
        product.setSlug("mochi-notif-" + UUID.randomUUID().toString().substring(0, 8));
        product.setTargetSpecies(TargetSpecies.ALL);
        product.setTargetAgeGroup(TargetAgeGroup.ALL);
        product.setStatus(ProductStatus.ACTIVE);
        Product saved = productRepository.saveAndFlush(product);
        createdProductIds.add(saved.getId());
        return saved;
    }

    private ProductVariant createVariant(Product product, String name, long price, int stock) {
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setName(name);
        variant.setSku("SKU-NTF-" + UUID.randomUUID().toString().substring(0, 8));
        variant.setPrice(price);
        variant.setStockQty(stock);
        return productVariantRepository.saveAndFlush(variant);
    }

    private Pet createPet(User owner, String name, PetSpecies species, BigDecimal weightKg) {
        Pet pet = new Pet();
        pet.setOwner(owner);
        pet.setName(name);
        pet.setSpecies(species);
        pet.setWeightKg(weightKg);
        return petRepository.saveAndFlush(pet);
    }

    private ServiceItem createServiceWithDogRule(String name, long price, int durationMinutes) {
        ServiceItem service = new ServiceItem();
        service.setName(name);
        service.setType(ServiceType.SPA);
        service.setDescription("Integration test service");
        service.setActive(true);
        ServiceItem saved = serviceItemRepository.saveAndFlush(service);
        createdServiceIds.add(saved.getId());

        ServicePriceRule rule = new ServicePriceRule();
        rule.setService(saved);
        rule.setSpecies(PriceRuleSpecies.DOG);
        rule.setMinWeightKg(new BigDecimal("0.00"));
        rule.setMaxWeightKg(new BigDecimal("30.00"));
        rule.setPrice(price);
        rule.setDurationMinutes(durationMinutes);
        servicePriceRuleRepository.saveAndFlush(rule);

        return saved;
    }

    private void saveShift(User staff, short dayOfWeek, LocalTime start, LocalTime end) {
        StaffShift shift = new StaffShift();
        shift.setStaffId(staff.getId());
        shift.setDayOfWeek(dayOfWeek);
        shift.setStartTime(start);
        shift.setEndTime(end);
        staffShiftRepository.saveAndFlush(shift);
    }

    private TestUser createTestUser(String prefix, UserRole role) {
        String email = prefix + "." + UUID.randomUUID().toString().substring(0, 8) + "@petcare.local";
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("Secret123!"));
        user.setFullName(prefix);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        String token = jwtService.generateAccessToken(saved);
        return new TestUser(saved, token);
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private static String bearer(TestUser user) {
        return "Bearer " + user.token();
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

    private static String placeholders(int count) {
        return String.join(", ", Collections.nCopies(count, "?"));
    }

    private static Object[] concat(Object[] first, Object[] second) {
        Object[] result = new Object[first.length + second.length];
        System.arraycopy(first, 0, result, 0, first.length);
        System.arraycopy(second, 0, result, first.length, second.length);
        return result;
    }

    private record TestUser(User user, String token) {
    }
}
