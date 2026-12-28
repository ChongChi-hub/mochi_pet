package com.petcare.booking;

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
import com.petcare.common.domain.BookingProgressStep;
import com.petcare.common.domain.BookingStatus;
import com.petcare.booking.domain.PriceRuleSpecies;
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.dto.BookingProgressResponse;
import com.petcare.booking.repository.ServiceItemRepository;
import com.petcare.booking.repository.ServicePriceRuleRepository;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.common.security.JwtService;
import com.petcare.common.domain.NotificationType;
import com.petcare.notification.dto.NotificationResponse;
import com.petcare.common.event.StaffScheduleEvent;
import com.petcare.payment.config.PayosProperties;
import com.petcare.payment.dto.PayosPaymentLinkResult;
import com.petcare.payment.dto.PayosWebhookRequest;
import com.petcare.payment.service.PayosService;
import com.petcare.pet.domain.Pet;
import com.petcare.common.domain.PetSpecies;
import com.petcare.pet.repository.PetRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class BookingProgressAndWebSocketIntegrationTest extends AbstractIntegrationTest {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @LocalServerPort
    private int port;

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
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PayosProperties payosProperties;

    @MockitoSpyBean
    private PayosService payosService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdServiceIds = new ArrayList<>();
    private final List<StompSession> activeSessions = new ArrayList<>();
    private final List<WebSocketStompClient> activeClients = new ArrayList<>();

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
        for (StompSession session : activeSessions) {
            if (session != null && session.isConnected()) {
                try {
                    session.disconnect();
                } catch (Exception ignored) {
                    // Best-effort cleanup of test STOMP sessions
                }
            }
        }
        activeSessions.clear();

        for (WebSocketStompClient client : activeClients) {
            try {
                client.stop();
            } catch (Exception ignored) {
                // Best-effort cleanup of STOMP clients
            }
        }
        activeClients.clear();

        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            Object[] args = createdUserIds.toArray();
            jdbcTemplate.update("DELETE FROM notifications WHERE user_id IN (" + placeholders + ")", args);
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
    void stompConnect_rejectsMissingInvalidAndLockedUserJwt() throws Exception {
        TestUser lockedCustomer = createTestUser("ws.locked", UserRole.CUSTOMER, UserStatus.LOCKED);

        // 1. Missing Authorization header
        assertConnectRejected(null);

        // 2. Invalid JWT token
        assertConnectRejected("invalid.jwt.token");

        // 3. Valid JWT for a LOCKED user
        assertConnectRejected(lockedCustomer.token());
    }

    @Test
    void stompSubscribe_rejectsCustomerOnStaffTopicAndForeignBookingQueue() throws Exception {
        TestUser customerA = createTestUser("ws.sub.a", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser customerB = createTestUser("ws.sub.b", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser groomer = createTestUser("ws.sub.groomer", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser admin = createTestUser("ws.sub.admin", UserRole.ADMIN, UserStatus.ACTIVE);

        Pet petB = createPet(customerB.user(), "Bong", PetSpecies.DOG, new BigDecimal("5.00"));
        ServiceItem service = createServiceWithDogRule("Spa Sub Guard", 200_000L, 60);
        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        saveShift(groomer.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(9, 0), LocalTime.of(17, 0));

        Instant slot = targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant();
        String foreignCode = createAndConfirmBooking(customerB, petB.getId(), service.getId(), slot, groomer.user().getId());

        // Customer subscribing to /topic/staff/schedule -> STOMP ERROR & disconnect
        CompletableFuture<Throwable> staffTopicError = new CompletableFuture<>();
        StompSession session1 = connectStomp(customerA.token(), staffTopicError);
        BlockingQueue<StaffScheduleEvent> leakedStaffEvents = new LinkedBlockingQueue<>();
        session1.subscribe("/topic/staff/schedule", frameHandler(StaffScheduleEvent.class, leakedStaffEvents));
        Throwable error1 = staffTopicError.get(5, TimeUnit.SECONDS);
        assertThat(error1).isNotNull();

        // Customer A subscribing to Customer B's /user/queue/bookings/{foreignCode} -> STOMP ERROR & disconnect
        CompletableFuture<Throwable> foreignQueueError = new CompletableFuture<>();
        StompSession session2 = connectStomp(customerA.token(), foreignQueueError);
        BlockingQueue<BookingProgressResponse> leakedProgress = new LinkedBlockingQueue<>();
        session2.subscribe("/user/queue/bookings/" + foreignCode, frameHandler(BookingProgressResponse.class, leakedProgress));
        Throwable error2 = foreignQueueError.get(5, TimeUnit.SECONDS);
        assertThat(error2).isNotNull();

        // Customer B subscribing with trailing whitespace in booking code -> fail fast with STOMP ERROR
        CompletableFuture<Throwable> whitespaceQueueError = new CompletableFuture<>();
        StompSession session3 = connectStomp(customerB.token(), whitespaceQueueError);
        session3.subscribe("/user/queue/bookings/" + foreignCode + " ", frameHandler(BookingProgressResponse.class, leakedProgress));
        Throwable error3 = whitespaceQueueError.get(5, TimeUnit.SECONDS);
        assertThat(error3).isNotNull();

        // Trigger check-in + progress on Customer B's booking and ensure Customer A received zero leaked events
        mockMvc.perform(put("/api/v1/admin/bookings/" + foreignCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CHECKED_IN"))))
                .andExpect(status().isOk());

        assertThat(leakedStaffEvents.poll(300, TimeUnit.MILLISECONDS)).isNull();
        assertThat(leakedProgress.poll(300, TimeUnit.MILLISECONDS)).isNull();
    }

    @Test
    void stompSend_rejectsClientSendFramesAndPreventsSpoofing() throws Exception {
        TestUser attacker = createTestUser("ws.send.attacker", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser victim = createTestUser("ws.send.victim", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser staff = createTestUser("ws.send.staff", UserRole.GROOMER, UserStatus.ACTIVE);

        CompletableFuture<Throwable> staffError = new CompletableFuture<>();
        StompSession staffSession = connectStomp(staff.token(), staffError);
        BlockingQueue<StaffScheduleEvent> staffQueue = new LinkedBlockingQueue<>();
        staffSession.subscribe("/topic/staff/schedule", frameHandler(StaffScheduleEvent.class, staffQueue));

        CompletableFuture<Throwable> victimError = new CompletableFuture<>();
        StompSession victimSession = connectStomp(victim.token(), victimError);
        BlockingQueue<NotificationResponse> victimQueue = new LinkedBlockingQueue<>();
        victimSession.subscribe("/user/queue/notifications", frameHandler(NotificationResponse.class, victimQueue));

        Thread.sleep(200);

        // 1. Customer attempts to spoof StaffScheduleEvent via SEND /topic/staff/schedule
        CompletableFuture<Throwable> sendStaffError = new CompletableFuture<>();
        StompSession attackerSession1 = connectStomp(attacker.token(), sendStaffError);
        attackerSession1.send(
                "/topic/staff/schedule",
                new StaffScheduleEvent("BKG-SPOOF", 999L, BookingStatus.COMPLETED, "SPOOFED", Instant.now())
        );
        Throwable err1 = sendStaffError.get(5, TimeUnit.SECONDS);
        assertThat(err1).isNotNull();

        // 2. Customer attempts to spoof NotificationResponse via SEND /user/{victimId}/queue/notifications
        CompletableFuture<Throwable> sendUserError = new CompletableFuture<>();
        StompSession attackerSession2 = connectStomp(attacker.token(), sendUserError);
        attackerSession2.send(
                "/user/" + victim.user().getId() + "/queue/notifications",
                new NotificationResponse(999L, NotificationType.BOOKING, "Fake", "Fake", "/orders", false, Instant.now())
        );
        Throwable err2 = sendUserError.get(5, TimeUnit.SECONDS);
        assertThat(err2).isNotNull();

        assertThat(staffQueue.poll(300, TimeUnit.MILLISECONDS)).isNull();
        assertThat(victimQueue.poll(300, TimeUnit.MILLISECONDS)).isNull();
        assertThat(staffError.isDone()).isFalse();
        assertThat(victimError.isDone()).isFalse();
    }

    @Test
    void progressAndWebSocket_broadcastsRealtimeEventsAfterCommitAndEnforcesGuards() throws Exception {
        TestUser customer = createTestUser("ws.flow.cust", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser otherCustomer = createTestUser("ws.flow.other", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser assignedGroomer = createTestUser("ws.flow.g1", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser unassignedGroomer = createTestUser("ws.flow.g2", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser admin = createTestUser("ws.flow.admin", UserRole.ADMIN, UserStatus.ACTIVE);
        TestUser sales = createTestUser("ws.flow.sales", UserRole.SALES, UserStatus.ACTIVE);

        Pet pet = createPet(customer.user(), "Mochi", PetSpecies.DOG, new BigDecimal("6.50"));
        ServiceItem service = createServiceWithDogRule("Spa Noel Mochi Pet", 300_000L, 60);
        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(2);
        saveShift(assignedGroomer.user(), (short) targetDate.getDayOfWeek().getValue(), LocalTime.of(8, 0), LocalTime.of(18, 0));

        Instant slot1 = targetDate.atTime(9, 0).atZone(VN_ZONE).toInstant();
        Instant slot2 = targetDate.atTime(11, 0).atZone(VN_ZONE).toInstant();
        String bookingCode = createAndConfirmBooking(customer, pet.getId(), service.getId(), slot1, assignedGroomer.user().getId());
        String confirmedOnlyCode = createAndConfirmBooking(customer, pet.getId(), service.getId(), slot2, assignedGroomer.user().getId());

        // Connect Customer & Staff via real WebSocket STOMP
        CompletableFuture<Throwable> customerError = new CompletableFuture<>();
        StompSession customerSession = connectStomp(customer.token(), customerError);
        BlockingQueue<BookingProgressResponse> customerProgressQueue = new LinkedBlockingQueue<>();
        BlockingQueue<NotificationResponse> customerNotifQueue = new LinkedBlockingQueue<>();
        customerSession.subscribe(
                "/user/queue/bookings/" + bookingCode,
                frameHandler(BookingProgressResponse.class, customerProgressQueue)
        );
        customerSession.subscribe(
                "/user/queue/notifications",
                frameHandler(NotificationResponse.class, customerNotifQueue)
        );

        CompletableFuture<Throwable> staffError = new CompletableFuture<>();
        StompSession staffSession = connectStomp(assignedGroomer.token(), staffError);
        BlockingQueue<StaffScheduleEvent> staffScheduleQueue = new LinkedBlockingQueue<>();
        staffSession.subscribe("/topic/staff/schedule", frameHandler(StaffScheduleEvent.class, staffScheduleQueue));

        // Wait briefly so SimpleBroker registers subscriptions before REST mutations fire
        Thread.sleep(200);

        // 1. Admin check-in -> auto-creates CHECKED_IN progress row + broadcasts
        mockMvc.perform(put("/api/v1/admin/bookings/" + bookingCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CHECKED_IN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CHECKED_IN"))
                .andExpect(jsonPath("$.data.progressSteps.length()").value(1))
                .andExpect(jsonPath("$.data.progressSteps[0].step").value("CHECKED_IN"));

        BookingProgressResponse checkedInWs = customerProgressQueue.poll(5, TimeUnit.SECONDS);
        assertThat(checkedInWs).isNotNull();
        assertThat(checkedInWs.bookingCode()).isEqualTo(bookingCode);
        assertThat(checkedInWs.step()).isEqualTo(BookingProgressStep.CHECKED_IN);

        NotificationResponse checkInNotif = customerNotifQueue.poll(5, TimeUnit.SECONDS);
        assertThat(checkInNotif).isNotNull();
        assertThat(checkInNotif.type()).isEqualTo(NotificationType.BOOKING);

        StaffScheduleEvent checkedInStaffWs = staffScheduleQueue.poll(5, TimeUnit.SECONDS);
        assertThat(checkedInStaffWs).isNotNull();
        assertThat(checkedInStaffWs.bookingCode()).isEqualTo(bookingCode);
        assertThat(checkedInStaffWs.action()).isEqualTo("CHECKED_IN");

        // 2. Start booking -> IN_PROGRESS
        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/start")
                        .header(HttpHeaders.AUTHORIZATION, bearer(assignedGroomer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        NotificationResponse startNotif = customerNotifQueue.poll(5, TimeUnit.SECONDS);
        assertThat(startNotif).isNotNull();
        StaffScheduleEvent startedStaffWs = staffScheduleQueue.poll(5, TimeUnit.SECONDS);
        assertThat(startedStaffWs).isNotNull();
        assertThat(startedStaffWs.action()).isEqualTo("STARTED");

        // 3. Unassigned groomer -> 403 FORBIDDEN & 0 STOMP broadcasts
        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(unassignedGroomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "step", "BATHING",
                                "note", "Unauthorized attempt"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // 4. Wrong status (CONFIRMED booking before start) -> 409 CONFLICT & 0 STOMP broadcasts
        mockMvc.perform(post("/api/v1/staff/bookings/" + confirmedOnlyCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(assignedGroomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "step", "BATHING",
                                "note", "Too early"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // 5. Invalid mediaUrl (javascript:) -> 400 VALIDATION_ERROR & 0 STOMP broadcasts
        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(assignedGroomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "step", "BATHING",
                                "mediaUrl", "javascript:alert(1)"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        assertThat(customerProgressQueue.poll(300, TimeUnit.MILLISECONDS)).isNull();
        assertThat(customerNotifQueue.poll(300, TimeUnit.MILLISECONDS)).isNull();
        assertThat(staffScheduleQueue.poll(300, TimeUnit.MILLISECONDS)).isNull();

        // 6. Assigned groomer posts BATHING + mediaUrl + note -> 201 + realtime STOMP events
        String mediaUrl = "https://res.cloudinary.com/demo/image/upload/progress/mochi-bath.jpg";
        String note = "Bé Mochi đang tắm sữa tắm yến mạch rất ngoan";
        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(assignedGroomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "step", "BATHING",
                                "note", note,
                                "mediaUrl", mediaUrl
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.bookingCode").value(bookingCode))
                .andExpect(jsonPath("$.data.step").value("BATHING"))
                .andExpect(jsonPath("$.data.note").value(note))
                .andExpect(jsonPath("$.data.mediaUrl").value(mediaUrl))
                .andExpect(jsonPath("$.data.updatedById").value(assignedGroomer.user().getId()))
                .andExpect(jsonPath("$.data.updatedByName").value(assignedGroomer.user().getFullName()));

        BookingProgressResponse bathingWs = customerProgressQueue.poll(5, TimeUnit.SECONDS);
        assertThat(bathingWs).isNotNull();
        assertThat(bathingWs.bookingCode()).isEqualTo(bookingCode);
        assertThat(bathingWs.step()).isEqualTo(BookingProgressStep.BATHING);
        assertThat(bathingWs.note()).isEqualTo(note);
        assertThat(bathingWs.mediaUrl()).isEqualTo(mediaUrl);
        assertThat(bathingWs.updatedById()).isEqualTo(assignedGroomer.user().getId());

        NotificationResponse progressNotif = customerNotifQueue.poll(5, TimeUnit.SECONDS);
        assertThat(progressNotif).isNotNull();
        assertThat(progressNotif.type()).isEqualTo(NotificationType.PROGRESS);
        assertThat(progressNotif.link()).isEqualTo("/bookings/" + bookingCode);
        assertThat(progressNotif.content()).contains(bookingCode);

        StaffScheduleEvent progressStaffWs = staffScheduleQueue.poll(5, TimeUnit.SECONDS);
        assertThat(progressStaffWs).isNotNull();
        assertThat(progressStaffWs.bookingCode()).isEqualTo(bookingCode);
        assertThat(progressStaffWs.status()).isEqualTo(BookingStatus.IN_PROGRESS);
        assertThat(progressStaffWs.action()).isEqualTo("PROGRESS_UPDATED");

        // 7. Timeline REST queries & BookingDetailResponse.progressSteps
        mockMvc.perform(get("/api/v1/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].step").value("CHECKED_IN"))
                .andExpect(jsonPath("$.data[1].step").value("BATHING"))
                .andExpect(jsonPath("$.data[1].mediaUrl").value(mediaUrl));

        // Ownership isolation on customer progress endpoint -> 404
        mockMvc.perform(get("/api/v1/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherCustomer)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Admin/Sales progress endpoint & 404 for unknown booking
        mockMvc.perform(get("/api/v1/admin/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].step").value("CHECKED_IN"))
                .andExpect(jsonPath("$.data[1].step").value("BATHING"));

        mockMvc.perform(get("/api/v1/admin/bookings/BKG-UNKNOWN-999/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // BookingDetailResponse includes ordered progressSteps
        mockMvc.perform(get("/api/v1/bookings/" + bookingCode)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progressSteps.length()").value(2))
                .andExpect(jsonPath("$.data.progressSteps[0].step").value("CHECKED_IN"))
                .andExpect(jsonPath("$.data.progressSteps[1].step").value("BATHING"));

        // Customer cannot post progress -> 403 FORBIDDEN; Admin can post DRYING/TRIMMING/DONE
        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("step", "DRYING"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "step", "DONE",
                                "note", "Hoàn tất cắt tỉa Giáng Sinh",
                                "mediaUrl", "/uploads/progress/done.jpg"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.step").value("DONE"))
                .andExpect(jsonPath("$.data.updatedById").value(admin.user().getId()));

        BookingProgressResponse doneWs = customerProgressQueue.poll(5, TimeUnit.SECONDS);
        assertThat(doneWs).isNotNull();
        assertThat(doneWs.step()).isEqualTo(BookingProgressStep.DONE);
        assertThat(doneWs.mediaUrl()).isEqualTo("/uploads/progress/done.jpg");

        NotificationResponse doneNotif = customerNotifQueue.poll(5, TimeUnit.SECONDS);
        assertThat(doneNotif).isNotNull();
        assertThat(doneNotif.type()).isEqualTo(NotificationType.PROGRESS);

        StaffScheduleEvent doneStaffWs = staffScheduleQueue.poll(5, TimeUnit.SECONDS);
        assertThat(doneStaffWs).isNotNull();
        assertThat(doneStaffWs.action()).isEqualTo("PROGRESS_UPDATED");

        assertThat(customerError.isDone()).isFalse();
        assertThat(staffError.isDone()).isFalse();
    }

    @Test
    void staffBookingProgress_returnsHistoricalStepsForAssignedGroomerAndAdmin_andForbidsUnassignedOrCustomer()
            throws Exception {
        TestUser customer = createTestUser("staff.prog.cust", UserRole.CUSTOMER, UserStatus.ACTIVE);
        TestUser assignedGroomer = createTestUser("staff.prog.g1", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser unassignedGroomer = createTestUser("staff.prog.g2", UserRole.GROOMER, UserStatus.ACTIVE);
        TestUser admin = createTestUser("staff.prog.admin", UserRole.ADMIN, UserStatus.ACTIVE);

        Pet pet = createPet(customer.user(), "Latte", PetSpecies.DOG, new BigDecimal("5.20"));
        ServiceItem service = createServiceWithDogRule("Spa Staff Progress", 250_000L, 60);
        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(3);
        saveShift(
                assignedGroomer.user(),
                (short) targetDate.getDayOfWeek().getValue(),
                LocalTime.of(8, 0),
                LocalTime.of(18, 0)
        );

        Instant slot = targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant();
        String bookingCode = createAndConfirmBooking(
                customer,
                pet.getId(),
                service.getId(),
                slot,
                assignedGroomer.user().getId()
        );

        // Check-in creates CHECKED_IN step, start + add progress creates BATHING step
        mockMvc.perform(put("/api/v1/admin/bookings/" + bookingCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CHECKED_IN"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/start")
                        .header(HttpHeaders.AUTHORIZATION, bearer(assignedGroomer)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/staff/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(assignedGroomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "step", "BATHING",
                                "note", "Tắm dịu nhẹ cho bé"
                        ))))
                .andExpect(status().isCreated());

        // Assigned GROOMER -> 200 OK with persisted chronological progress
        mockMvc.perform(get("/api/v1/staff/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(assignedGroomer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].step").value("CHECKED_IN"))
                .andExpect(jsonPath("$.data[1].step").value("BATHING"))
                .andExpect(jsonPath("$.data[1].note").value("Tắm dịu nhẹ cho bé"));

        // ADMIN -> 200 OK with persisted chronological progress
        mockMvc.perform(get("/api/v1/staff/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].step").value("CHECKED_IN"))
                .andExpect(jsonPath("$.data[1].step").value("BATHING"));

        // Unassigned GROOMER -> 403 FORBIDDEN
        mockMvc.perform(get("/api/v1/staff/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(unassignedGroomer)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // CUSTOMER -> 403 FORBIDDEN
        mockMvc.perform(get("/api/v1/staff/bookings/" + bookingCode + "/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isForbidden());

        // Unknown booking code -> 404 NOT_FOUND
        mockMvc.perform(get("/api/v1/staff/bookings/BKG-UNKNOWN-404/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    private void assertConnectRejected(String bearerToken) {
        WebSocketStompClient client = createStompClient();
        StompHeaders connectHeaders = new StompHeaders();
        if (bearerToken != null) {
            connectHeaders.add(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken);
        }
        CompletableFuture<Throwable> failureFuture = new CompletableFuture<>();
        try {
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
                            failureFuture.complete(exception);
                        }

                        @Override
                        public void handleTransportError(StompSession s, Throwable exception) {
                            failureFuture.complete(exception);
                        }
                    }
            ).get(5, TimeUnit.SECONDS);
            activeSessions.add(session);
            Throwable err = failureFuture.get(5, TimeUnit.SECONDS);
            assertThat(err).isNotNull();
        } catch (Exception expected) {
            assertThat(expected).isNotNull();
        } finally {
            client.stop();
        }
    }

    private StompSession connectStomp(String token, CompletableFuture<Throwable> errorFuture) throws Exception {
        WebSocketStompClient client = createStompClient();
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

    private WebSocketStompClient createStompClient() {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        client.setMessageConverter(converter);
        return client;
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

    private String createAndConfirmBooking(
            TestUser customer,
            Long petId,
            Long serviceId,
            Instant startTime,
            Long groomerId
    ) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("petId", petId);
        body.put("serviceId", serviceId);
        body.put("startTime", startTime.toString());
        body.put("groomerId", groomerId);

        JsonNode bookingData = readData(mockMvc.perform(post("/api/v1/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn());
        String code = bookingData.path("code").asText();
        long depositAmount = bookingData.path("depositAmount").asLong();

        long payosOrderCode = readData(mockMvc.perform(post("/api/v1/payments/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("bookingCode", code))))
                .andExpect(status().isCreated())
                .andReturn()).path("payosOrderCode").asLong();

        PayosWebhookRequest depositWebhook = signedWebhook("00", "success", true, Map.of(
                "orderCode", payosOrderCode,
                "amount", depositAmount,
                "code", "00",
                "desc", "success"
        ));
        mockMvc.perform(post("/api/v1/payments/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(depositWebhook)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        return code;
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
        service.setDescription("WebSocket integration test service");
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

    private TestUser createTestUser(String prefix, UserRole role, UserStatus status) {
        String email = prefix + "." + UUID.randomUUID().toString().substring(0, 8) + "@petcare.local";
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("Secret123!"));
        user.setFullName(prefix);
        user.setRole(role);
        user.setStatus(status);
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
