package com.petcare.support;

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
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.repository.ServiceItemRepository;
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
import com.petcare.order.domain.Order;
import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.PaymentMethod;
import com.petcare.order.repository.OrderRepository;
import com.petcare.payment.domain.Payment;
import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.pet.domain.Pet;
import com.petcare.common.domain.PetSpecies;
import com.petcare.pet.repository.PetRepository;
import com.petcare.support.dto.SupportMessageResponse;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class SupportAndNavigationIntegrationTest extends AbstractIntegrationTest {

    @LocalServerPort
    private int port;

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
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private ServiceItemRepository serviceItemRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();
    private final List<Long> createdServiceIds = new ArrayList<>();
    private final List<Long> createdOrderIds = new ArrayList<>();
    private final List<Long> createdBookingIds = new ArrayList<>();
    private final List<StompSession> activeSessions = new ArrayList<>();
    private final List<WebSocketStompClient> activeClients = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (StompSession session : activeSessions) {
            if (session.isConnected()) {
                try {
                    session.disconnect();
                } catch (Exception ignored) {
                }
            }
        }
        activeSessions.clear();
        for (WebSocketStompClient client : activeClients) {
            try {
                client.stop();
            } catch (Exception ignored) {
            }
        }
        activeClients.clear();

        if (!createdUserIds.isEmpty()) {
            String userPlaceholders = placeholders(createdUserIds.size());
            Object[] userArgs = createdUserIds.toArray();
            jdbcTemplate.update(
                    "DELETE FROM support_messages WHERE ticket_id IN (SELECT id FROM support_tickets WHERE customer_id IN ("
                            + userPlaceholders + ")) OR sender_id IN (" + userPlaceholders + ")",
                    concat(userArgs, userArgs)
            );
            jdbcTemplate.update(
                    "DELETE FROM support_tickets WHERE customer_id IN (" + userPlaceholders + ")",
                    userArgs
            );
            jdbcTemplate.update(
                    "DELETE FROM notifications WHERE user_id IN (" + userPlaceholders + ")",
                    userArgs
            );
        }

        if (!createdOrderIds.isEmpty()) {
            String orderPlaceholders = placeholders(createdOrderIds.size());
            Object[] orderArgs = createdOrderIds.toArray();
            jdbcTemplate.update("DELETE FROM payments WHERE order_id IN (" + orderPlaceholders + ")", orderArgs);
            jdbcTemplate.update("DELETE FROM orders WHERE id IN (" + orderPlaceholders + ")", orderArgs);
        }

        if (!createdBookingIds.isEmpty()) {
            String bookingPlaceholders = placeholders(createdBookingIds.size());
            Object[] bookingArgs = createdBookingIds.toArray();
            jdbcTemplate.update("DELETE FROM payments WHERE booking_id IN (" + bookingPlaceholders + ")", bookingArgs);
            jdbcTemplate.update("DELETE FROM bookings WHERE id IN (" + bookingPlaceholders + ")", bookingArgs);
        }

        if (!createdUserIds.isEmpty()) {
            String userPlaceholders = placeholders(createdUserIds.size());
            Object[] userArgs = createdUserIds.toArray();
            jdbcTemplate.update("DELETE FROM pets WHERE owner_id IN (" + userPlaceholders + ")", userArgs);
        }

        if (!createdServiceIds.isEmpty()) {
            String servicePlaceholders = placeholders(createdServiceIds.size());
            jdbcTemplate.update("DELETE FROM services WHERE id IN (" + servicePlaceholders + ")", createdServiceIds.toArray());
        }

        if (!createdProductIds.isEmpty()) {
            String productPlaceholders = placeholders(createdProductIds.size());
            Object[] productArgs = createdProductIds.toArray();
            jdbcTemplate.update(
                    "DELETE FROM product_variants WHERE product_id IN (" + productPlaceholders + ")",
                    productArgs
            );
            jdbcTemplate.update("DELETE FROM products WHERE id IN (" + productPlaceholders + ")", productArgs);
        }

        if (!createdUserIds.isEmpty()) {
            String userPlaceholders = placeholders(createdUserIds.size());
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + userPlaceholders + ")", createdUserIds.toArray());
        }

        createdOrderIds.clear();
        createdBookingIds.clear();
        createdServiceIds.clear();
        createdProductIds.clear();
        createdUserIds.clear();
    }

    @Test
    void supportTicketLifecycle_updatesUnreadFlagsBadgesAndEnforcesClosedRule() throws Exception {
        TestUser admin = createTestUser("cskh.admin", UserRole.ADMIN);
        TestUser customer = createTestUser("cskh.customer", UserRole.CUSTOMER);

        long baselineAdminSupport = readData(mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andReturn()).path("adminSupport").asLong();

        // 1. Customer creates ticket -> unreadByAdmin = true, ADMIN adminSupport increments
        MvcResult createResult = mockMvc.perform(post("/api/v1/support/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subject", "Hỏi về lịch tắm cho bé Mochi",
                                "message", "Shop ơi bé nhà mình bị dị ứng hương liệu, có sữa tắm riêng không?"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.ticket.status").value("OPEN"))
                .andExpect(jsonPath("$.data.ticket.unreadByAdmin").value(true))
                .andExpect(jsonPath("$.data.ticket.unreadByCustomer").value(false))
                .andExpect(jsonPath("$.data.ticket.customerId").value(customer.user().getId()))
                .andExpect(jsonPath("$.data.messages.length()").value(1))
                .andExpect(jsonPath("$.data.messages[0].senderRole").value("CUSTOMER"))
                .andReturn();

        JsonNode createdData = readData(createResult);
        long ticketId = createdData.path("ticket").path("id").asLong();
        String ticketCode = createdData.path("ticket").path("code").asText();
        assertThat(ticketCode).startsWith("SUP-");

        mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.adminSupport").value(baselineAdminSupport + 1));

        // 2. Customer lists own tickets
        mockMvc.perform(get("/api/v1/support/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(ticketId))
                .andExpect(jsonPath("$.data[0].lastMessagePreview")
                        .value("Shop ơi bé nhà mình bị dị ứng hương liệu, có sữa tắm riêng không?"));

        // 3. Admin views ticket -> unreadByAdmin becomes false
        mockMvc.perform(get("/api/v1/admin/support/tickets/" + ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ticket.unreadByAdmin").value(false))
                .andExpect(jsonPath("$.data.ticket.status").value("OPEN"))
                .andExpect(jsonPath("$.data.messages.length()").value(1));

        // 4. Admin replies -> status ANSWERED, unreadByCustomer = true, CUSTOMER customerSupport = 1
        mockMvc.perform(post("/api/v1/admin/support/tickets/" + ticketId + "/reply")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "content", "Chào bạn, Mochi Pet có dòng sữa tắm yến mạch không hương liệu ạ."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ticket.status").value("ANSWERED"))
                .andExpect(jsonPath("$.data.ticket.unreadByAdmin").value(false))
                .andExpect(jsonPath("$.data.ticket.unreadByCustomer").value(true))
                .andExpect(jsonPath("$.data.messages.length()").value(2))
                .andExpect(jsonPath("$.data.messages[1].senderRole").value("ADMIN"));

        mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.adminSupport").value(baselineAdminSupport));

        mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerSupport").value(1));

        // 5. Customer views ticket -> unreadByCustomer = false, customerSupport returns to 0
        mockMvc.perform(get("/api/v1/support/tickets/" + ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ticket.unreadByCustomer").value(false))
                .andExpect(jsonPath("$.data.messages.length()").value(2));

        mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerSupport").value(0));

        // 6. Customer sends follow-up -> status back to OPEN, unreadByAdmin = true
        mockMvc.perform(post("/api/v1/support/tickets/" + ticketId + "/messages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "content", "Tuyệt quá, vậy mình đặt lịch cuối tuần nhé!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ticket.status").value("OPEN"))
                .andExpect(jsonPath("$.data.ticket.unreadByAdmin").value(true))
                .andExpect(jsonPath("$.data.ticket.unreadByCustomer").value(false))
                .andExpect(jsonPath("$.data.messages.length()").value(3));

        // Admin queue filter check: unreadOnly + q + status
        mockMvc.perform(get("/api/v1/admin/support/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .param("status", "OPEN")
                        .param("unreadOnly", "true")
                        .param("q", ticketCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(ticketId));

        // 7. Admin closes ticket -> customer cannot append new message (409)
        mockMvc.perform(put("/api/v1/admin/support/tickets/" + ticketId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CLOSED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ticket.status").value("CLOSED"));

        mockMvc.perform(post("/api/v1/support/tickets/" + ticketId + "/messages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("content", "Nhắn thêm sau khi đóng"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.message").value("Yêu cầu hỗ trợ này đã đóng"));
    }

    @Test
    void supportRbacAndOwnership_blocksUnauthorizedRolesAndForeignCustomers() throws Exception {
        TestUser owner = createTestUser("rbac.owner", UserRole.CUSTOMER);
        TestUser stranger = createTestUser("rbac.stranger", UserRole.CUSTOMER);
        TestUser sales = createTestUser("rbac.sales", UserRole.SALES);
        TestUser groomer = createTestUser("rbac.groomer", UserRole.GROOMER);
        TestUser shipper = createTestUser("rbac.shipper", UserRole.SHIPPER);
        TestUser admin = createTestUser("rbac.admin", UserRole.ADMIN);

        long ticketId = readData(mockMvc.perform(post("/api/v1/support/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subject", "Kiểm tra quyền truy cập",
                                "message", "Tin nhắn của chủ ticket"
                        ))))
                .andExpect(status().isCreated())
                .andReturn()).path("ticket").path("id").asLong();

        // Unauthenticated
        mockMvc.perform(get("/api/v1/support/tickets")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/support/tickets")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/navigation/badges")).andExpect(status().isUnauthorized());

        // Non-ADMIN roles get 403 on /api/v1/admin/support/**
        for (TestUser nonAdmin : List.of(sales, groomer, shipper, owner)) {
            mockMvc.perform(get("/api/v1/admin/support/tickets")
                            .header(HttpHeaders.AUTHORIZATION, bearer(nonAdmin)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/admin/support/tickets/" + ticketId + "/reply")
                            .header(HttpHeaders.AUTHORIZATION, bearer(nonAdmin))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("content", "Unauthorized reply"))))
                    .andExpect(status().isForbidden());
        }

        // Staff/Admin get 403 on customer /api/v1/support/**
        for (TestUser staff : List.of(admin, sales, groomer, shipper)) {
            mockMvc.perform(get("/api/v1/support/tickets")
                            .header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                    .andExpect(status().isForbidden());
        }

        // Stranger customer gets 403 on another customer's ticket
        mockMvc.perform(get("/api/v1/support/tickets/" + ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(stranger)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/support/tickets/" + ticketId + "/messages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(stranger))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("content", "Xem trộm"))))
                .andExpect(status().isForbidden());

        // Non-existent ticket ID returns 404
        mockMvc.perform(get("/api/v1/support/tickets/99999999")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isNotFound());
    }

    @Test
    void navigationBadges_returnsAccurateRoleScopedCountsForAllRoles() throws Exception {
        TestUser admin = createTestUser("nav.admin", UserRole.ADMIN);
        TestUser sales = createTestUser("nav.sales", UserRole.SALES);
        TestUser groomer1 = createTestUser("nav.groomer1", UserRole.GROOMER);
        TestUser groomer2 = createTestUser("nav.groomer2", UserRole.GROOMER);
        TestUser shipper1 = createTestUser("nav.shipper1", UserRole.SHIPPER);
        TestUser shipper2 = createTestUser("nav.shipper2", UserRole.SHIPPER);
        TestUser customer = createTestUser("nav.customer", UserRole.CUSTOMER);

        // Capture baselines for shared global counts
        JsonNode adminBase = readData(mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andReturn());
        long baseAdminOrders = adminBase.path("adminOrders").asLong();
        long baseAdminBookings = adminBase.path("adminBookings").asLong();
        long baseAdminInventory = adminBase.path("adminInventory").asLong();
        long baseAdminSupport = adminBase.path("adminSupport").asLong();
        long baseStaffBookings = adminBase.path("staffBookings").asLong();
        long baseShipperOrders = adminBase.path("shipperOrders").asLong();

        // Inventory fixtures: 1 active non-deleted low-stock (<=5), 1 hidden low-stock (ignored), 1 deleted low-stock (ignored), 1 active ok stock (>5)
        Product activeProd = createProduct("Nav Active", ProductStatus.ACTIVE, null);
        createVariant(activeProd, "Low Stock", 100_000L, 5);
        createVariant(activeProd, "Healthy Stock", 100_000L, 12);
        Product hiddenProd = createProduct("Nav Hidden", ProductStatus.HIDDEN, null);
        createVariant(hiddenProd, "Hidden Low", 100_000L, 2);
        Product deletedProd = createProduct("Nav Deleted", ProductStatus.ACTIVE, Instant.now());
        createVariant(deletedProd, "Deleted Low", 100_000L, 1);

        // Order fixtures:
        // +1 CONFIRMED, +1 PROCESSING, +1 DELIVERY_FAILED (shipper1) -> +3 adminOrders (SALES & ADMIN)
        // +1 READY_FOR_SHIPPING (unassigned) -> +1 shipperOrders (ADMIN & both shippers)
        // +1 CANCELLED with REFUND_PENDING payment -> +1 adminOrders for ADMIN only (not SALES)
        createOrder(customer.user(), OrderStatus.CONFIRMED, null);
        createOrder(customer.user(), OrderStatus.PROCESSING, null);
        createOrder(customer.user(), OrderStatus.DELIVERY_FAILED, shipper1.user());
        createOrder(customer.user(), OrderStatus.READY_FOR_SHIPPING, null);
        createOrder(customer.user(), OrderStatus.DELIVERY_FAILED, shipper2.user()); // +1 more DELIVERY_FAILED => +4 total orders in CONFIRMED/PROCESSING/DELIVERY_FAILED!
        Order cancelledOrder = createOrder(customer.user(), OrderStatus.CANCELLED, null);
        createPayment(cancelledOrder, PaymentStatus.REFUND_PENDING);

        // Booking fixtures:
        Pet pet = createPet(customer.user(), "Bong");
        ServiceItem service = createService("Nav Spa");
        Instant t1 = Instant.now().plus(1, ChronoUnit.DAYS);
        // groomer1: PENDING_DEPOSIT (+adminBookings), CONFIRMED (+adminBookings, +staffBookings), CHECKED_IN (+staffBookings)
        createBooking(customer.user(), pet, service, groomer1.user(), BookingStatus.PENDING_DEPOSIT, t1);
        createBooking(customer.user(), pet, service, groomer1.user(), BookingStatus.CONFIRMED, t1.plus(2, ChronoUnit.HOURS));
        createBooking(customer.user(), pet, service, groomer1.user(), BookingStatus.CHECKED_IN, t1.plus(4, ChronoUnit.HOURS));
        // groomer2: IN_PROGRESS (+staffBookings)
        createBooking(customer.user(), pet, service, groomer2.user(), BookingStatus.IN_PROGRESS, t1.plus(6, ChronoUnit.HOURS));

        // Support ticket fixture: 1 OPEN (unreadByAdmin = true), 1 ANSWERED (unreadByCustomer = true)
        long openTicketId = readData(mockMvc.perform(post("/api/v1/support/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("subject", "Open", "message", "Need help"))))
                .andExpect(status().isCreated())
                .andReturn()).path("ticket").path("id").asLong();
        long answeredTicketId = readData(mockMvc.perform(post("/api/v1/support/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("subject", "Answered", "message", "Help 2"))))
                .andExpect(status().isCreated())
                .andReturn()).path("ticket").path("id").asLong();
        mockMvc.perform(post("/api/v1/admin/support/tickets/" + answeredTicketId + "/reply")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("content", "Here is the answer"))))
                .andExpect(status().isOk());

        // Customer notifications: 2 ORDER, 1 BOOKING, 1 PROGRESS, 1 REMINDER (all unread), plus 1 read ORDER
        createNotification(customer.user(), NotificationType.ORDER, false);
        createNotification(customer.user(), NotificationType.ORDER, false);
        createNotification(customer.user(), NotificationType.ORDER, true);
        createNotification(customer.user(), NotificationType.BOOKING, false);
        createNotification(customer.user(), NotificationType.PROGRESS, false);
        createNotification(customer.user(), NotificationType.REMINDER, false);
        createNotification(shipper1.user(), NotificationType.ORDER, false);

        // Verify ADMIN
        mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.adminOrders").value(baseAdminOrders + 5)) // 4 orders + 1 refund_pending
                .andExpect(jsonPath("$.data.adminBookings").value(baseAdminBookings + 2)) // PENDING_DEPOSIT + CONFIRMED
                .andExpect(jsonPath("$.data.adminInventory").value(baseAdminInventory + 1))
                .andExpect(jsonPath("$.data.adminSupport").value(baseAdminSupport + 1)) // openTicketId
                .andExpect(jsonPath("$.data.staffBookings").value(baseStaffBookings + 3)) // CONFIRMED + CHECKED_IN + IN_PROGRESS
                .andExpect(jsonPath("$.data.shipperOrders").value(baseShipperOrders + 1)) // unassigned READY_FOR_SHIPPING
                .andExpect(jsonPath("$.data.customerOrders").value(0))
                .andExpect(jsonPath("$.data.customerBookings").value(0))
                .andExpect(jsonPath("$.data.customerSupport").value(0))
                .andExpect(jsonPath("$.data.unreadNotifications").value(0));

        // Verify SALES (no refund_pending, no adminSupport, no staffBookings, no shipperOrders)
        mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.adminOrders").value(baseAdminOrders + 4))
                .andExpect(jsonPath("$.data.adminBookings").value(baseAdminBookings + 2))
                .andExpect(jsonPath("$.data.adminInventory").value(baseAdminInventory + 1))
                .andExpect(jsonPath("$.data.adminSupport").value(0))
                .andExpect(jsonPath("$.data.staffBookings").value(0))
                .andExpect(jsonPath("$.data.shipperOrders").value(0))
                .andExpect(jsonPath("$.data.customerOrders").value(0))
                .andExpect(jsonPath("$.data.customerBookings").value(0))
                .andExpect(jsonPath("$.data.customerSupport").value(0))
                .andExpect(jsonPath("$.data.unreadNotifications").value(0));

        // Verify GROOMER 1 (2 active assigned: CONFIRMED, CHECKED_IN) & GROOMER 2 (1 active assigned: IN_PROGRESS)
        mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.adminOrders").value(0))
                .andExpect(jsonPath("$.data.adminBookings").value(0))
                .andExpect(jsonPath("$.data.adminInventory").value(0))
                .andExpect(jsonPath("$.data.adminSupport").value(0))
                .andExpect(jsonPath("$.data.staffBookings").value(2))
                .andExpect(jsonPath("$.data.shipperOrders").value(0))
                .andExpect(jsonPath("$.data.unreadNotifications").value(0));

        mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.staffBookings").value(1));

        // Verify SHIPPER 1 (unassigned READY_FOR_SHIPPING + own DELIVERY_FAILED)
        mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.adminOrders").value(0))
                .andExpect(jsonPath("$.data.adminBookings").value(0))
                .andExpect(jsonPath("$.data.adminInventory").value(0))
                .andExpect(jsonPath("$.data.adminSupport").value(0))
                .andExpect(jsonPath("$.data.staffBookings").value(0))
                .andExpect(jsonPath("$.data.shipperOrders").value(baseShipperOrders + 2))
                .andExpect(jsonPath("$.data.unreadNotifications").value(1));

        // Verify CUSTOMER
        mockMvc.perform(get("/api/v1/navigation/badges")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.adminOrders").value(0))
                .andExpect(jsonPath("$.data.adminBookings").value(0))
                .andExpect(jsonPath("$.data.adminInventory").value(0))
                .andExpect(jsonPath("$.data.adminSupport").value(0))
                .andExpect(jsonPath("$.data.staffBookings").value(0))
                .andExpect(jsonPath("$.data.shipperOrders").value(0))
                .andExpect(jsonPath("$.data.customerOrders").value(2))
                .andExpect(jsonPath("$.data.customerBookings").value(2)) // 1 BOOKING + 1 PROGRESS
                .andExpect(jsonPath("$.data.customerSupport").value(1)) // answeredTicketId
                .andExpect(jsonPath("$.data.unreadNotifications").value(5));

        assertThat(openTicketId).isPositive();
    }

    @Test
    void stompSupport_broadcastsAfterCommitAndEnforcesSubscriptionSecurity() throws Exception {
        TestUser admin = createTestUser("ws.sup.admin", UserRole.ADMIN);
        TestUser sales = createTestUser("ws.sup.sales", UserRole.SALES);
        TestUser groomer = createTestUser("ws.sup.groomer", UserRole.GROOMER);
        TestUser owner = createTestUser("ws.sup.owner", UserRole.CUSTOMER);
        TestUser stranger = createTestUser("ws.sup.stranger", UserRole.CUSTOMER);

        // 1. Admin subscribes to /topic/staff/support; Customer, SALES, and GROOMER cannot subscribe to /topic/staff/support
        CompletableFuture<Throwable> adminTopicErr = new CompletableFuture<>();
        StompSession adminSession = connectStomp(admin.token(), adminTopicErr);
        BlockingQueue<SupportMessageResponse> staffQueue = new LinkedBlockingQueue<>();
        adminSession.subscribe("/topic/staff/support", frameHandler(SupportMessageResponse.class, staffQueue));

        CompletableFuture<Throwable> customerTopicErr = new CompletableFuture<>();
        StompSession badCustomerSession = connectStomp(owner.token(), customerTopicErr);
        badCustomerSession.subscribe("/topic/staff/support", frameHandler(SupportMessageResponse.class, new LinkedBlockingQueue<>()));
        assertThat(customerTopicErr.get(5, TimeUnit.SECONDS)).isNotNull();

        CompletableFuture<Throwable> salesTopicErr = new CompletableFuture<>();
        StompSession badSalesSession = connectStomp(sales.token(), salesTopicErr);
        badSalesSession.subscribe("/topic/staff/support", frameHandler(SupportMessageResponse.class, new LinkedBlockingQueue<>()));
        assertThat(salesTopicErr.get(5, TimeUnit.SECONDS)).isNotNull();

        CompletableFuture<Throwable> groomerTopicErr = new CompletableFuture<>();
        StompSession badGroomerSession = connectStomp(groomer.token(), groomerTopicErr);
        badGroomerSession.subscribe("/topic/staff/support", frameHandler(SupportMessageResponse.class, new LinkedBlockingQueue<>()));
        assertThat(groomerTopicErr.get(5, TimeUnit.SECONDS)).isNotNull();

        Thread.sleep(200);

        // 2. Owner creates ticket -> admin receives SupportMessageResponse on /topic/staff/support
        long ticketId = readData(mockMvc.perform(post("/api/v1/support/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subject", "WebSocket Live Support",
                                "message", "Tin nhắn mở ticket realtime"
                        ))))
                .andExpect(status().isCreated())
                .andReturn()).path("ticket").path("id").asLong();

        SupportMessageResponse firstPush = staffQueue.poll(5, TimeUnit.SECONDS);
        assertThat(firstPush).isNotNull();
        assertThat(firstPush.ticketId()).isEqualTo(ticketId);
        assertThat(firstPush.content()).isEqualTo("Tin nhắn mở ticket realtime");
        assertThat(adminTopicErr.isDone()).isFalse();

        // 3. Stranger subscribes to /user/queue/support/{ticketId} -> STOMP ERROR
        CompletableFuture<Throwable> strangerQueueErr = new CompletableFuture<>();
        StompSession strangerSession = connectStomp(stranger.token(), strangerQueueErr);
        BlockingQueue<SupportMessageResponse> leakedMessages = new LinkedBlockingQueue<>();
        strangerSession.subscribe("/user/queue/support/" + ticketId, frameHandler(SupportMessageResponse.class, leakedMessages));
        assertThat(strangerQueueErr.get(5, TimeUnit.SECONDS)).isNotNull();

        // 4. Owner subscribes to /user/queue/support and /user/queue/support/{ticketId} -> receives admin reply
        CompletableFuture<Throwable> ownerErr = new CompletableFuture<>();
        StompSession ownerSession = connectStomp(owner.token(), ownerErr);
        BlockingQueue<SupportMessageResponse> ownerBadgeQueue = new LinkedBlockingQueue<>();
        BlockingQueue<SupportMessageResponse> ownerThreadQueue = new LinkedBlockingQueue<>();
        ownerSession.subscribe("/user/queue/support", frameHandler(SupportMessageResponse.class, ownerBadgeQueue));
        ownerSession.subscribe("/user/queue/support/" + ticketId, frameHandler(SupportMessageResponse.class, ownerThreadQueue));

        Thread.sleep(200);

        mockMvc.perform(post("/api/v1/admin/support/tickets/" + ticketId + "/reply")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("content", "Admin đã nhận được yêu cầu"))))
                .andExpect(status().isOk());

        SupportMessageResponse threadMsg = ownerThreadQueue.poll(5, TimeUnit.SECONDS);
        SupportMessageResponse badgeMsg = ownerBadgeQueue.poll(5, TimeUnit.SECONDS);
        assertThat(threadMsg).isNotNull();
        assertThat(threadMsg.content()).isEqualTo("Admin đã nhận được yêu cầu");
        assertThat(badgeMsg).isNotNull();
        assertThat(badgeMsg.ticketId()).isEqualTo(ticketId);
        assertThat(leakedMessages.poll(300, TimeUnit.MILLISECONDS)).isNull();
        assertThat(ownerErr.isDone()).isFalse();
    }

    private Product createProduct(String name, ProductStatus status, Instant deletedAt) {
        Category category = categoryRepository.findAll().stream().findFirst().orElseThrow();
        Product product = new Product();
        product.setCategory(category);
        product.setName(name);
        product.setSlug("nav-prod-" + UUID.randomUUID().toString().substring(0, 8));
        product.setTargetSpecies(TargetSpecies.ALL);
        product.setTargetAgeGroup(TargetAgeGroup.ALL);
        product.setStatus(status);
        product.setDeletedAt(deletedAt);
        Product saved = productRepository.saveAndFlush(product);
        createdProductIds.add(saved.getId());
        return saved;
    }

    private void createVariant(Product product, String name, long price, int stockQty) {
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setName(name);
        variant.setSku("SKU-NAV-" + UUID.randomUUID().toString().substring(0, 8));
        variant.setPrice(price);
        variant.setStockQty(stockQty);
        productVariantRepository.saveAndFlush(variant);
    }

    private Order createOrder(User customer, OrderStatus status, User shipper) {
        Order order = new Order();
        order.setCode("ORD-NAV-" + UUID.randomUUID().toString().substring(0, 8));
        order.setUserId(customer.getId());
        order.setStatus(status);
        order.setSubtotal(100_000L);
        order.setShippingFee(20_000L);
        order.setDiscount(0L);
        order.setTotal(120_000L);
        order.setReceiverName(customer.getFullName());
        order.setReceiverPhone("0901234567");
        order.setShippingAddress("123 Le Loi, Q1");
        order.setPaymentMethod(PaymentMethod.COD);
        order.setPaymentStatus(OrderPaymentStatus.PENDING);
        if (shipper != null) {
            order.setShipperId(shipper.getId());
            order.setShipperName(shipper.getFullName());
            order.setShipperPhone(shipper.getPhone());
        }
        Order saved = orderRepository.saveAndFlush(order);
        createdOrderIds.add(saved.getId());
        return saved;
    }

    private void createPayment(Order order, PaymentStatus status) {
        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setOrderCode(order.getCode());
        payment.setUserId(order.getUserId());
        payment.setPaymentType(PaymentType.ORDER_FULL);
        payment.setProvider(PaymentProvider.PAYOS);
        payment.setTxnRef("TXN-" + UUID.randomUUID().toString().substring(0, 8));
        payment.setAmount(order.getTotal());
        payment.setStatus(status);
        paymentRepository.saveAndFlush(payment);
    }

    private Pet createPet(User owner, String name) {
        Pet pet = new Pet();
        pet.setOwner(owner);
        pet.setName(name);
        pet.setSpecies(PetSpecies.DOG);
        pet.setWeightKg(new BigDecimal("5.00"));
        return petRepository.saveAndFlush(pet);
    }

    private ServiceItem createService(String name) {
        ServiceItem service = new ServiceItem();
        service.setName(name);
        service.setType(ServiceType.SPA);
        service.setDescription("Nav test service");
        service.setActive(true);
        ServiceItem saved = serviceItemRepository.saveAndFlush(service);
        createdServiceIds.add(saved.getId());
        return saved;
    }

    private void createBooking(
            User customer,
            Pet pet,
            ServiceItem service,
            User groomer,
            BookingStatus status,
            Instant startTime
    ) {
        Booking booking = new Booking();
        booking.setCode("BKG-NAV-" + UUID.randomUUID().toString().substring(0, 8));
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
        booking.setEndTime(startTime.plus(60, ChronoUnit.MINUTES));
        booking.setStatus(status);
        booking.setTotalAmount(200_000L);
        booking.setDepositAmount(60_000L);
        booking.setHoldExpiresAt(Instant.now().plus(30, ChronoUnit.MINUTES));
        Booking saved = bookingRepository.saveAndFlush(booking);
        createdBookingIds.add(saved.getId());
    }

    private void createNotification(User user, NotificationType type, boolean read) {
        Notification notification = new Notification();
        notification.setUserId(user.getId());
        notification.setType(type);
        notification.setTitle("Test " + type.name());
        notification.setContent("Content");
        notification.setRead(read);
        notificationRepository.saveAndFlush(notification);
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

    private StompSession connectStomp(String token, CompletableFuture<Throwable> errorFuture) throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        client.setMessageConverter(converter);
        activeClients.add(client);

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add(HttpHeaders.AUTHORIZATION, "Bearer " + token);

        StompSession session = client.connectAsync(
                "ws://localhost:" + port + "/ws",
                new WebSocketHttpHeaders(),
                connectHeaders,
                new StompSessionHandlerAdapter() {
                    @Override
                    public void handleException(
                            StompSession s,
                            StompCommand command,
                            StompHeaders headers,
                            byte[] payload,
                            Throwable exception
                    ) {
                        errorFuture.complete(exception);
                    }

                    @Override
                    public void handleTransportError(StompSession s, Throwable exception) {
                        errorFuture.complete(exception);
                    }
                }
        ).get(5, TimeUnit.SECONDS);
        activeSessions.add(session);
        return session;
    }

    private static <T> StompFrameHandler frameHandler(Class<T> payloadType, BlockingQueue<T> queue) {
        return new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return payloadType;
            }

            @Override
            @SuppressWarnings("unchecked")
            public void handleFrame(StompHeaders headers, Object payload) {
                if (payload != null) {
                    queue.offer((T) payload);
                }
            }
        };
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private static String bearer(TestUser user) {
        return "Bearer " + user.token();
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
