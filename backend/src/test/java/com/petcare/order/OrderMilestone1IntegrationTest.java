package com.petcare.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.branch.domain.StoreBranch;
import com.petcare.branch.repository.StoreBranchRepository;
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
import com.petcare.order.domain.Order;
import com.petcare.common.dto.OrderLocationPayload;
import com.petcare.order.repository.OrderRepository;
import com.petcare.order.service.OrderService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.Address;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.AddressRepository;
import com.petcare.user.repository.UserRepository;
import com.petcare.voucher.domain.Voucher;
import com.petcare.voucher.domain.VoucherDiscountType;
import com.petcare.voucher.repository.VoucherRepository;
import java.lang.reflect.Type;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
class OrderMilestone1IntegrationTest extends AbstractIntegrationTest {

    private static final String CART_ITEMS_ENDPOINT = "/api/v1/cart/items";
    private static final String ORDERS_ENDPOINT = "/api/v1/orders";
    private static final String ADMIN_ORDERS_ENDPOINT = "/api/v1/admin/orders";
    private static final String SHIPPER_ORDERS_ENDPOINT = "/api/v1/shipper/orders";

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private StoreBranchRepository storeBranchRepository;

    @Autowired
    private VoucherRepository voucherRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();
    private final List<StompSession> activeSessions = new ArrayList<>();
    private final List<WebSocketStompClient> activeClients = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (StompSession session : activeSessions) {
            if (session.isConnected()) {
                session.disconnect();
            }
        }
        activeSessions.clear();
        for (WebSocketStompClient client : activeClients) {
            client.stop();
        }
        activeClients.clear();

        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            Object[] args = createdUserIds.toArray();
            jdbcTemplate.update("DELETE FROM notifications WHERE user_id IN (" + placeholders + ")", args);
            jdbcTemplate.update(
                    "DELETE FROM payments WHERE order_id IN (SELECT id FROM orders WHERE user_id IN (" + placeholders + "))",
                    args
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
            jdbcTemplate.update("DELETE FROM addresses WHERE user_id IN (" + placeholders + ")", args);
        }
        jdbcTemplate.update("DELETE FROM vouchers");
        jdbcTemplate.update("DELETE FROM store_branches");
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
        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
            createdUserIds.clear();
        }
    }

    @Test
    void shippingQuoteAndCheckout_calculateDistanceFeesFromNearestActiveBranch() throws Exception {
        TestUser customer = createTestUser("shipfee.cust", UserRole.CUSTOMER);
        StoreBranch branchQ1 = createBranch("Mochi Pet Q1", true, 10.7756, 106.7019, true);
        createBranch("Mochi Pet Far Inactive", false, 10.9556, 106.7019, false);

        // 1. Within 3 km (~1.11 km) under 500k -> 15,000 VND
        mockMvc.perform(post(ORDERS_ENDPOINT + "/shipping-quote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingLatitude", 10.7856,
                                "shippingLongitude", 106.7019,
                                "subtotal", 200_000L
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.branchId").value(branchQ1.getId()))
                .andExpect(jsonPath("$.data.branchName").value("Mochi Pet Q1"))
                .andExpect(jsonPath("$.data.distanceKm").value(1.11))
                .andExpect(jsonPath("$.data.shippingFee").value(15_000L))
                .andExpect(jsonPath("$.data.freeShippingApplied").value(false));

        // 2. Beyond 3 km (~5.56 km) under 500k -> ceil(5.56)=6 -> 15k + (6-3)*5k = 30,000 VND
        mockMvc.perform(post(ORDERS_ENDPOINT + "/shipping-quote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingLatitude", 10.8256,
                                "shippingLongitude", 106.7019,
                                "subtotal", 200_000L
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.distanceKm").value(5.56))
                .andExpect(jsonPath("$.data.shippingFee").value(30_000L))
                .andExpect(jsonPath("$.data.freeShippingApplied").value(false));

        // 3. >= 500k within 15 km (~5.56 km) -> 0 VND (free shipping)
        mockMvc.perform(post(ORDERS_ENDPOINT + "/shipping-quote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingLatitude", 10.8256,
                                "shippingLongitude", 106.7019,
                                "subtotal", 500_000L
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shippingFee").value(0L))
                .andExpect(jsonPath("$.data.freeShippingApplied").value(true));

        // 4. >= 500k beyond 15 km (~20.02 km) -> ceil(20.02)=21 -> 15k + (21-3)*5k = 105,000 VND
        mockMvc.perform(post(ORDERS_ENDPOINT + "/shipping-quote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shippingLatitude", 10.9556,
                                "shippingLongitude", 106.7019,
                                "subtotal", 600_000L
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.distanceKm").value(20.02))
                .andExpect(jsonPath("$.data.shippingFee").value(105_000L))
                .andExpect(jsonPath("$.data.freeShippingApplied").value(false));

        // 5. Saved address coordinates used on shipping-quote and checkout
        Address savedAddress = createAddressWithCoords(customer.user(), 10.7856, 106.7019);
        mockMvc.perform(post(ORDERS_ENDPOINT + "/shipping-quote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "addressId", savedAddress.getId(),
                                "subtotal", 150_000L
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.branchId").value(branchQ1.getId()))
                .andExpect(jsonPath("$.data.shippingFee").value(15_000L));

        Product product = createTestProduct("Mochi Distance Kibble");
        ProductVariant variant = createVariant(product, "1kg", 150_000L, 10);
        addCartItem(customer, variant.getId(), 1);

        mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "addressId", savedAddress.getId(),
                                "paymentMethod", "COD"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.branchId").value(branchQ1.getId()))
                .andExpect(jsonPath("$.data.branchName").value("Mochi Pet Q1"))
                .andExpect(jsonPath("$.data.shippingDistanceKm").value(1.11))
                .andExpect(jsonPath("$.data.shippingLat").value(10.7856))
                .andExpect(jsonPath("$.data.shippingLng").value(106.7019))
                .andExpect(jsonPath("$.data.shippingFee").value(15_000L))
                .andExpect(jsonPath("$.data.total").value(165_000L));
    }

    @Test
    void concurrentCheckoutWithSingleUseVoucher_allowsOneAndCancelAndPayosExpireReleaseUsage() throws Exception {
        TestUser customerA = createTestUser("vconc.a", UserRole.CUSTOMER);
        TestUser customerB = createTestUser("vconc.b", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Voucher Snack");
        ProductVariant variant = createVariant(product, "Pack", 200_000L, 10);

        Voucher voucher = new Voucher();
        voucher.setCode("ONLYONE");
        voucher.setName("Giảm 50k duy nhất 1 lượt");
        voucher.setDiscountType(VoucherDiscountType.FIXED);
        voucher.setDiscountValue(50_000L);
        voucher.setMinOrderAmount(100_000L);
        voucher.setUsageLimit(1);
        voucher.setUsedCount(0);
        voucher.setStartsAt(Instant.now().minus(1, ChronoUnit.HOURS));
        voucher.setEndsAt(Instant.now().plus(2, ChronoUnit.DAYS));
        voucher.setActive(true);
        voucher = voucherRepository.saveAndFlush(voucher);

        addCartItem(customerA, variant.getId(), 1);
        addCartItem(customerB, variant.getId(), 1);

        String payload = objectMapper.writeValueAsString(Map.of(
                "receiverName", "Khach Hang",
                "receiverPhone", "0901234567",
                "shippingAddress", "123 Le Loi, Q1, TP.HCM",
                "paymentMethod", "COD",
                "voucherCode", "onlyone"
        ));

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<CheckoutResult> results = new ArrayList<>();
        try {
            List<Future<CheckoutResult>> futures = new ArrayList<>();
            for (TestUser cust : List.of(customerA, customerB)) {
                Callable<CheckoutResult> task = () -> {
                    ready.countDown();
                    assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                    MvcResult res = mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                                    .header(HttpHeaders.AUTHORIZATION, bearer(cust))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(payload))
                            .andReturn();
                    JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
                    return new CheckoutResult(
                            cust,
                            res.getResponse().getStatus(),
                            root.path("data").path("code").asText(""),
                            root.path("data").path("discount").asLong(0),
                            root.path("data").path("total").asLong(0),
                            root.path("error").path("code").asText("")
                    );
                };
                futures.add(executor.submit(task));
            }

            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            for (Future<CheckoutResult> future : futures) {
                results.add(future.get(15, TimeUnit.SECONDS));
            }
        } finally {
            executor.shutdownNow();
        }

        List<CheckoutResult> created = results.stream().filter(r -> r.status() == 201).toList();
        List<CheckoutResult> conflicts = results.stream().filter(r -> r.status() == 409).toList();
        assertThat(created).hasSize(1);
        assertThat(conflicts).hasSize(1);
        assertThat(conflicts.get(0).errorCode()).isEqualTo("CONFLICT");

        // 200k - 50k + 30k (fallback standard fee) = 180k
        CheckoutResult winner = created.get(0);
        assertThat(winner.discount()).isEqualTo(50_000L);
        assertThat(winner.total()).isEqualTo(180_000L);
        assertThat(voucherRepository.findById(voucher.getId()).orElseThrow().getUsedCount()).isEqualTo(1);

        // Cancel winning order -> releases voucher usage back to 0
        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + winner.orderCode() + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(winner.customer())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        assertThat(voucherRepository.findById(voucher.getId()).orElseThrow().getUsedCount()).isZero();

        // Losing customer can now use the released voucher via PAYOS, then PayOS expiry releases it again
        TestUser loser = conflicts.get(0).customer();
        MvcResult payosOrderResult = mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(loser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Khach Hang",
                                "receiverPhone", "0901234567",
                                "shippingAddress", "123 Le Loi, Q1, TP.HCM",
                                "paymentMethod", "PAYOS",
                                "voucherCode", "ONLYONE"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.voucherCode").value("ONLYONE"))
                .andExpect(jsonPath("$.data.discount").value(50_000L))
                .andReturn();

        String payosCode = readData(payosOrderResult).path("code").asText();
        assertThat(voucherRepository.findById(voucher.getId()).orElseThrow().getUsedCount()).isEqualTo(1);

        Instant overdueTime = Instant.now().minus(35, ChronoUnit.MINUTES);
        jdbcTemplate.update("UPDATE orders SET created_at = ? WHERE code = ?", Timestamp.from(overdueTime), payosCode);
        orderService.expireOverduePendingPayosOrders(Instant.now().minus(30, ChronoUnit.MINUTES));

        assertThat(voucherRepository.findById(voucher.getId()).orElseThrow().getUsedCount()).isZero();
    }

    @Test
    void shipperLiveLocation_updatesCoordinatesOnShippingBroadcastsStompAndEnforcesGuards() throws Exception {
        TestUser customer = createTestUser("loc.cust", UserRole.CUSTOMER);
        TestUser otherCustomer = createTestUser("loc.other", UserRole.CUSTOMER);
        TestUser admin = createTestUser("loc.admin", UserRole.ADMIN);
        TestUser shipper1 = createTestUser("loc.shipper1", UserRole.SHIPPER);
        TestUser shipper2 = createTestUser("loc.shipper2", UserRole.SHIPPER);

        Product product = createTestProduct("Mochi GPS Collar");
        ProductVariant variant = createVariant(product, "Standard", 220_000L, 5);
        addCartItem(customer, variant.getId(), 1);

        String orderCode = readData(mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Nguyen C",
                                "receiverPhone", "0905556667",
                                "shippingAddress", "10 Le Duan, Q1, TP.HCM",
                                "paymentMethod", "COD"
                        ))))
                .andExpect(status().isCreated())
                .andReturn()).path("code").asText();

        // Advance CONFIRMED -> PROCESSING -> READY_FOR_SHIPPING
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + orderCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "PROCESSING"))))
                .andExpect(status().isOk());
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + orderCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "READY_FOR_SHIPPING"))))
                .andExpect(status().isOk());

        // Location update before SHIPPING -> 409 CONFLICT
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/location")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "latitude", 10.78,
                                "longitude", 106.70
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Shipper1 accepts order -> SHIPPING
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1)))
                .andExpect(status().isOk());

        // Shipper2 (non-owner) attempts location update -> 403 FORBIDDEN
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/location")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "latitude", 10.78,
                                "longitude", 106.70
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // Foreign customer & shipper cannot subscribe to /user/queue/orders/{orderCode}/location
        CompletableFuture<String> foreignError = new CompletableFuture<>();
        StompSession foreignSession = connectStomp(otherCustomer.token(), foreignError);
        foreignSession.subscribe("/user/queue/orders/" + orderCode + "/location", noopHandler(OrderLocationPayload.class));
        assertThat(foreignError.get(5, TimeUnit.SECONDS)).contains("Access denied");

        CompletableFuture<String> shipperError = new CompletableFuture<>();
        StompSession shipperSession = connectStomp(shipper1.token(), shipperError);
        shipperSession.subscribe("/user/queue/orders/" + orderCode + "/location", noopHandler(OrderLocationPayload.class));
        assertThat(shipperError.get(5, TimeUnit.SECONDS)).contains("Access denied");

        // Customer owner subscribes and receives AFTER_COMMIT live location payload
        CompletableFuture<String> ownerError = new CompletableFuture<>();
        StompSession ownerSession = connectStomp(customer.token(), ownerError);
        BlockingQueue<OrderLocationPayload> locationQueue = new LinkedBlockingQueue<>();
        ownerSession.subscribe("/user/queue/orders/" + orderCode + "/location", queueHandler(OrderLocationPayload.class, locationQueue));
        Thread.sleep(250);

        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/location")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "latitude", 10.7812,
                                "longitude", 106.7045
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shipperLat").value(10.7812))
                .andExpect(jsonPath("$.data.shipperLng").value(106.7045))
                .andExpect(jsonPath("$.data.shipperLocationUpdatedAt").isNotEmpty());

        OrderLocationPayload pushed = locationQueue.poll(5, TimeUnit.SECONDS);
        assertThat(pushed).isNotNull();
        assertThat(pushed.orderCode()).isEqualTo(orderCode);
        assertThat(pushed.latitude()).isEqualTo(10.7812);
        assertThat(pushed.longitude()).isEqualTo(106.7045);
        assertThat(pushed.updatedAt()).isNotNull();
        assertThat(ownerError.isDone()).isFalse();

        Order persisted = orderRepository.findByCode(orderCode).orElseThrow();
        assertThat(persisted.getShipperLat()).isEqualTo(10.7812);
        assertThat(persisted.getShipperLng()).isEqualTo(106.7045);
        assertThat(persisted.getShipperLocationUpdatedAt()).isNotNull();
    }

    private StompSession connectStomp(String accessToken, CompletableFuture<String> errorFuture) throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        client.setMessageConverter(converter);
        activeClients.add(client);

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);

        StompSession session = client.connectAsync(
                "ws://localhost:" + port + "/ws",
                new WebSocketHttpHeaders(),
                connectHeaders,
                new StompSessionHandlerAdapter() {
                    @Override
                    public void handleFrame(StompHeaders headers, Object payload) {
                        errorFuture.complete(headers.getFirst("message"));
                    }

                    @Override
                    public void handleException(
                            StompSession session,
                            StompCommand command,
                            StompHeaders headers,
                            byte[] payload,
                            Throwable exception
                    ) {
                        errorFuture.complete(exception.getMessage());
                    }

                    @Override
                    public void handleTransportError(StompSession session, Throwable exception) {
                        if (!errorFuture.isDone()) {
                            errorFuture.complete(exception.getMessage());
                        }
                    }
                }
        ).get(5, TimeUnit.SECONDS);
        activeSessions.add(session);
        return session;
    }

    private <T> StompFrameHandler noopHandler(Class<T> type) {
        return new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return type;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
            }
        };
    }

    private <T> StompFrameHandler queueHandler(Class<T> type, BlockingQueue<T> queue) {
        return new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return type;
            }

            @Override
            @SuppressWarnings("unchecked")
            public void handleFrame(StompHeaders headers, Object payload) {
                queue.add((T) payload);
            }
        };
    }

    private StoreBranch createBranch(
            String name,
            boolean isHeadquarters,
            double latitude,
            double longitude,
            boolean isActive
    ) {
        StoreBranch branch = new StoreBranch();
        branch.setName(name);
        branch.setHeadquarters(isHeadquarters);
        branch.setAddress("Test address for " + name);
        branch.setPhone("02800001111");
        branch.setLatitude(latitude);
        branch.setLongitude(longitude);
        branch.setActive(isActive);
        return storeBranchRepository.saveAndFlush(branch);
    }

    private Address createAddressWithCoords(User user, double latitude, double longitude) {
        Address address = new Address();
        address.setUser(user);
        address.setReceiverName("Saved Receiver");
        address.setPhone("0901112233");
        address.setStreet("100 Le Loi");
        address.setWard("Ben Thanh");
        address.setDistrict("District 1");
        address.setProvince("Ho Chi Minh City");
        address.setDefault(true);
        address.setLatitude(latitude);
        address.setLongitude(longitude);
        return addressRepository.saveAndFlush(address);
    }

    private void addCartItem(TestUser customer, Long variantId, int quantity) throws Exception {
        mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", variantId,
                                "quantity", quantity
                        ))))
                .andExpect(status().isOk());
    }

    private Product createTestProduct(String name) {
        Category category = categoryRepository.findAllByOrderByIdAsc().stream().findFirst().orElseThrow();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Product product = new Product();
        product.setCategory(category);
        product.setName(name);
        product.setSlug("test-m1-" + suffix);
        product.setDescription("Milestone 1 test product");
        product.setTargetSpecies(TargetSpecies.DOG);
        product.setTargetAgeGroup(TargetAgeGroup.ALL);
        product.setConsumable(true);
        product.setStatus(ProductStatus.ACTIVE);
        Product saved = productRepository.saveAndFlush(product);
        createdProductIds.add(saved.getId());
        return saved;
    }

    private ProductVariant createVariant(Product product, String name, long price, int stockQty) {
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setName(name);
        variant.setSku("SKU-M1-" + suffix);
        variant.setPrice(price);
        variant.setStockQty(stockQty);
        return productVariantRepository.saveAndFlush(variant);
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

    private static String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private record TestUser(User user, String token) {
    }

    private record CheckoutResult(
            TestUser customer,
            int status,
            String orderCode,
            long discount,
            long total,
            String errorCode
    ) {
    }
}
