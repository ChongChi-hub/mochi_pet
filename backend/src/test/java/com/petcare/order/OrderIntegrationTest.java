package com.petcare.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.InventoryMovement;
import com.petcare.catalog.domain.InventoryMovementReason;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import com.petcare.catalog.repository.CategoryRepository;
import com.petcare.catalog.repository.InventoryMovementRepository;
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
import com.petcare.order.service.OrderService;
import com.petcare.payment.domain.Payment;
import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.Address;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.AddressRepository;
import com.petcare.user.repository.UserRepository;
import com.petcare.voucher.domain.Voucher;
import com.petcare.voucher.domain.VoucherDiscountType;
import com.petcare.voucher.domain.VoucherScope;
import com.petcare.voucher.repository.VoucherRepository;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class OrderIntegrationTest extends AbstractIntegrationTest {

    private static final String CART_ITEMS_ENDPOINT = "/api/v1/cart/items";
    private static final String ORDERS_ENDPOINT = "/api/v1/orders";
    private static final String ADMIN_ORDERS_ENDPOINT = "/api/v1/admin/orders";
    private static final String SHIPPER_ORDERS_ENDPOINT = "/api/v1/shipper/orders";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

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
    private InventoryMovementRepository inventoryMovementRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private VoucherRepository voucherRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();
    private final List<Long> createdVoucherIds = new ArrayList<>();

    @AfterEach
    void cleanUpTestData() {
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
        if (!createdVoucherIds.isEmpty()) {
            String placeholders = placeholders(createdVoucherIds.size());
            jdbcTemplate.update("DELETE FROM vouchers WHERE id IN (" + placeholders + ")", createdVoucherIds.toArray());
            createdVoucherIds.clear();
        }
    }

    @Test
    void codCheckout_computesServerPricingSnapshotsItemsDeductsStockAndClearsCart() throws Exception {
        TestUser customer = createTestUser("order.cod", UserRole.CUSTOMER);
        Product productA = createTestProduct("Mochi Salmon Kibble", ProductStatus.ACTIVE, null);
        ProductVariant variantA = createVariant(productA, "Gói 1kg", 120_000L, 10);
        Product productB = createTestProduct("Mochi Feather Wand", ProductStatus.ACTIVE, null);
        ProductVariant variantB = createVariant(productB, "Cỡ vừa", 45_000L, 5);

        // Under 500k: 2 * 120k + 1 * 45k = 285k -> shippingFee = 30k, total = 315k
        addCartItem(customer, variantA.getId(), 2);
        addCartItem(customer, variantB.getId(), 1);

        Map<String, Object> bogusPayload = new LinkedHashMap<>();
        bogusPayload.put("receiverName", "Nguyen Van A");
        bogusPayload.put("receiverPhone", "0901234567");
        bogusPayload.put("shippingAddress", "123 Le Loi, Q1, TP.HCM");
        bogusPayload.put("paymentMethod", "COD");
        bogusPayload.put("note", "Giao giờ hành chính");
        bogusPayload.put("subtotal", 1);
        bogusPayload.put("shippingFee", 0);
        bogusPayload.put("total", 1);

        MvcResult underThresholdResult = mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bogusPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.code").isNotEmpty())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.paymentMethod").value("COD"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.subtotal").value(285_000))
                .andExpect(jsonPath("$.data.shippingFee").value(30_000))
                .andExpect(jsonPath("$.data.discount").value(0))
                .andExpect(jsonPath("$.data.total").value(315_000))
                .andExpect(jsonPath("$.data.receiverName").value("Nguyen Van A"))
                .andExpect(jsonPath("$.data.receiverPhone").value("0901234567"))
                .andExpect(jsonPath("$.data.shippingAddress").value("123 Le Loi, Q1, TP.HCM"))
                .andExpect(jsonPath("$.data.note").value("Giao giờ hành chính"))
                .andExpect(jsonPath("$.data.canCancel").value(true))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].productName").value("Mochi Salmon Kibble"))
                .andExpect(jsonPath("$.data.items[0].variantName").value("Gói 1kg"))
                .andExpect(jsonPath("$.data.items[0].sku").value(variantA.getSku()))
                .andExpect(jsonPath("$.data.items[0].unitPrice").value(120_000))
                .andExpect(jsonPath("$.data.items[0].quantity").value(2))
                .andExpect(jsonPath("$.data.items[0].lineTotal").value(240_000))
                .andReturn();

        long orderId = readData(underThresholdResult).path("id").asLong();
        assertThat(productVariantRepository.findById(variantA.getId()).orElseThrow().getStockQty()).isEqualTo(8);
        assertThat(productVariantRepository.findById(variantB.getId()).orElseThrow().getStockQty()).isEqualTo(4);

        List<InventoryMovement> movementsA = inventoryMovementRepository.findByVariantIdOrderByCreatedAtDescIdDesc(variantA.getId());
        assertThat(movementsA).hasSize(1);
        assertThat(movementsA.get(0).getReason()).isEqualTo(InventoryMovementReason.ORDER);
        assertThat(movementsA.get(0).getDelta()).isEqualTo(-2);
        assertThat(movementsA.get(0).getRefId()).isEqualTo(orderId);
        assertThat(movementsA.get(0).getCreatedByUserId()).isEqualTo(customer.user().getId());

        // Cart cleared
        mockMvc.perform(get("/api/v1/cart")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));

        // >= 500k with saved Address -> free shipping + PayOS PENDING_PAYMENT
        Address savedAddress = createAddress(customer.user(), "Tran Thi B", "0912345678");
        addCartItem(customer, variantA.getId(), 5); // 5 * 120k = 600k >= 500k -> shippingFee = 0

        mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "addressId", savedAddress.getId(),
                                "paymentMethod", "PAYOS"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.data.paymentMethod").value("PAYOS"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.subtotal").value(600_000))
                .andExpect(jsonPath("$.data.shippingFee").value(0))
                .andExpect(jsonPath("$.data.total").value(600_000))
                .andExpect(jsonPath("$.data.receiverName").value("Tran Thi B"))
                .andExpect(jsonPath("$.data.receiverPhone").value("0912345678"))
                .andExpect(jsonPath("$.data.shippingAddress").value("45 Nguyen Hue, Ben Nghe, District 1, Ho Chi Minh City"));
    }

    @Test
    void checkoutValidationAndOwnership_rejectsForeignAddressEmptyCartBlankManualAddressAndRollsBackPartialStock() throws Exception {
        TestUser customerA = createTestUser("order.ownerA", UserRole.CUSTOMER);
        TestUser customerB = createTestUser("order.ownerB", UserRole.CUSTOMER);
        Address addressB = createAddress(customerB.user(), "Owner B", "0999888777");

        // Empty cart -> 400 VALIDATION_ERROR
        mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Nguyen A",
                                "receiverPhone", "0901112223",
                                "shippingAddress", "123 Street",
                                "paymentMethod", "COD"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        Product product1 = createTestProduct("Mochi Snack 1", ProductStatus.ACTIVE, null);
        ProductVariant variant1 = createVariant(product1, "100g", 50_000L, 5);
        Product product2 = createTestProduct("Mochi Snack 2", ProductStatus.ACTIVE, null);
        ProductVariant variant2 = createVariant(product2, "100g", 60_000L, 2);

        addCartItem(customerA, variant1.getId(), 2);
        addCartItem(customerA, variant2.getId(), 2);

        // Foreign addressId -> 404 NOT_FOUND
        mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "addressId", addressB.getId(),
                                "paymentMethod", "COD"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Blank manual address without addressId -> 400 VALIDATION_ERROR
        mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "   ",
                                "receiverPhone", "0901112223",
                                "shippingAddress", "123 Street",
                                "paymentMethod", "COD"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Drop variant2 stock below cart qty -> 409 OUT_OF_STOCK and variant1 stock rolled back
        variant2.setStockQty(1);
        variant2 = productVariantRepository.saveAndFlush(variant2);

        mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Nguyen A",
                                "receiverPhone", "0901112223",
                                "shippingAddress", "123 Street",
                                "paymentMethod", "COD"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("OUT_OF_STOCK"));

        assertThat(productVariantRepository.findById(variant1.getId()).orElseThrow().getStockQty()).isEqualTo(5);
        assertThat(productVariantRepository.findById(variant2.getId()).orElseThrow().getStockQty()).isEqualTo(1);
        assertThat(inventoryMovementRepository.findByVariantIdOrderByCreatedAtDescIdDesc(variant1.getId())).isEmpty();

        // Restoring variant2 stock, then hiding product2 -> 409 OUT_OF_STOCK at checkout
        variant2.setStockQty(2);
        variant2 = productVariantRepository.saveAndFlush(variant2);
        product2.setStatus(ProductStatus.HIDDEN);
        product2 = productRepository.saveAndFlush(product2);

        mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Nguyen A",
                                "receiverPhone", "0901112223",
                                "shippingAddress", "123 Street",
                                "paymentMethod", "COD"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("OUT_OF_STOCK"));

        assertThat(productVariantRepository.findById(variant1.getId()).orElseThrow().getStockQty()).isEqualTo(5);
    }

    @Test
    void concurrentCheckout_eightThreadsForStockThree_allowsThreeAndRejectsFiveWithoutNegativeStock() throws Exception {
        Product product = createTestProduct("Mochi Limited Christmas Box", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Limited Box", 250_000L, 3);

        int threads = 8;
        List<TestUser> customers = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            TestUser customer = createTestUser("order.conc." + i, UserRole.CUSTOMER);
            addCartItem(customer, variant.getId(), 1);
            customers.add(customer);
        }

        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);

        String payload = objectMapper.writeValueAsString(Map.of(
                "receiverName", "Concurrent Buyer",
                "receiverPhone", "0900000001",
                "shippingAddress", "100 Le Loi, District 1, HCMC",
                "paymentMethod", "COD"
        ));

        try {
            List<Future<CheckoutAttempt>> futures = new ArrayList<>();
            for (TestUser customer : customers) {
                Callable<CheckoutAttempt> task = () -> {
                    readyLatch.countDown();
                    assertThat(startLatch.await(10, TimeUnit.SECONDS)).isTrue();
                    MvcResult result = mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                                    .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(payload))
                            .andReturn();
                    JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
                    return new CheckoutAttempt(result.getResponse().getStatus(), root.path("error").path("code").asText(""));
                };
                futures.add(executor.submit(task));
            }

            assertThat(readyLatch.await(10, TimeUnit.SECONDS)).isTrue();
            startLatch.countDown();

            List<CheckoutAttempt> attempts = new ArrayList<>();
            for (Future<CheckoutAttempt> future : futures) {
                attempts.add(future.get(15, TimeUnit.SECONDS));
            }

            long createdCount = attempts.stream().filter(a -> a.status() == 201).count();
            long outOfStockCount = attempts.stream()
                    .filter(a -> a.status() == 409 && "OUT_OF_STOCK".equals(a.errorCode()))
                    .count();

            assertThat(createdCount).isEqualTo(3);
            assertThat(outOfStockCount).isEqualTo(5);
        } finally {
            executor.shutdownNow();
        }

        ProductVariant reloaded = productVariantRepository.findById(variant.getId()).orElseThrow();
        assertThat(reloaded.getStockQty()).isZero();

        List<InventoryMovement> movements = inventoryMovementRepository.findByVariantIdOrderByCreatedAtDescIdDesc(variant.getId());
        assertThat(movements).hasSize(3);
        assertThat(movements).allSatisfy(movement -> {
            assertThat(movement.getReason()).isEqualTo(InventoryMovementReason.ORDER);
            assertThat(movement.getDelta()).isEqualTo(-1);
            assertThat(movement.getRefId()).isNotNull();
        });
    }

    @Test
    void customerOrderHistoryAndCancellation_enforcesOwnershipAllowedStatusesAndPaymentRefundPending() throws Exception {
        TestUser customerA = createTestUser("order.histA", UserRole.CUSTOMER);
        TestUser customerB = createTestUser("order.histB", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Cat Tree", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "3 tầng", 400_000L, 10);

        addCartItem(customerA, variant.getId(), 2);
        String codCode = checkoutAndReturnCode(customerA, "COD");

        addCartItem(customerA, variant.getId(), 1);
        String payosCode = checkoutAndReturnCode(customerA, "PAYOS");

        // List with pagination and status filter
        mockMvc.perform(get(ORDERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.meta.total").value(2))
                .andExpect(jsonPath("$.data[0].code").value(payosCode))
                .andExpect(jsonPath("$.data[1].code").value(codCode))
                .andExpect(jsonPath("$.data[1].itemCount").value(2));

        mockMvc.perform(get(ORDERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value(codCode));

        // Customer B cannot view or cancel Customer A's order -> 404
        mockMvc.perform(get(ORDERS_ENDPOINT + "/" + codCode)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + codCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Customer A cancels COD CONFIRMED order -> stock restored (+2), CANCEL movement written
        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + codCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("FAILED"))
                .andExpect(jsonPath("$.data.canCancel").value(false));

        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(9);
        List<InventoryMovement> movements = inventoryMovementRepository.findByVariantIdOrderByCreatedAtDescIdDesc(variant.getId());
        assertThat(movements.stream().filter(m -> m.getReason() == InventoryMovementReason.CANCEL))
                .singleElement()
                .satisfies(m -> assertThat(m.getDelta()).isEqualTo(2));

        // Paid PayOS order cancelled -> Payment transitions SUCCESS -> REFUND_PENDING, order.paymentStatus remains PAID
        Order payosOrder = orderRepository.findByCode(payosCode).orElseThrow();
        payosOrder.setStatus(OrderStatus.CONFIRMED);
        payosOrder.setPaymentStatus(OrderPaymentStatus.PAID);
        orderRepository.saveAndFlush(payosOrder);

        Payment paidPayment = new Payment();
        paidPayment.setOrderId(payosOrder.getId());
        paidPayment.setOrderCode(payosOrder.getCode());
        paidPayment.setUserId(payosOrder.getUserId());
        paidPayment.setPaymentType(PaymentType.ORDER_FULL);
        paidPayment.setProvider(PaymentProvider.PAYOS);
        paidPayment.setTxnRef("PAYOS-PAID-" + System.nanoTime());
        paidPayment.setAmount(payosOrder.getTotal());
        paidPayment.setStatus(PaymentStatus.SUCCESS);
        paidPayment.setPaidAt(Instant.now());
        paidPayment = paymentRepository.saveAndFlush(paidPayment);

        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + payosCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.data.latestPaymentStatus").value("REFUND_PENDING"));

        assertThat(paymentRepository.findById(paidPayment.getId()).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.REFUND_PENDING);
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(10);

        mockMvc.perform(get(ORDERS_ENDPOINT)
                        .param("q", payosCode)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == '" + payosCode + "')].refundPending").value(true));

        // SHIPPING order cannot be cancelled -> 409 CONFLICT
        addCartItem(customerA, variant.getId(), 1);
        String shippingCode = checkoutAndReturnCode(customerA, "COD");
        Order shippingOrder = orderRepository.findByCode(shippingCode).orElseThrow();
        shippingOrder.setStatus(OrderStatus.SHIPPING);
        orderRepository.saveAndFlush(shippingOrder);

        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + shippingCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(9);
    }

    @Test
    void adminOrdersWorkflow_enforcesRbacFiltersTransitionsAndCodPaymentRecordOnCompletion() throws Exception {
        TestUser customer = createTestUser("order.admin.cust", UserRole.CUSTOMER);
        TestUser sales = createTestUser("order.admin.sales", UserRole.SALES);
        TestUser shipper = createTestUser("order.admin.shipper", UserRole.SHIPPER);
        TestUser admin = createTestUser("order.admin.admin", UserRole.ADMIN);

        // RBAC checks
        mockMvc.perform(get(ADMIN_ORDERS_ENDPOINT))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(ADMIN_ORDERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(ADMIN_ORDERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper)))
                .andExpect(status().isForbidden());

        Product product = createTestProduct("Mochi Winter Sweater", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Size L", 180_000L, 6);

        addCartItem(customer, variant.getId(), 2);
        String codCode = checkoutAndReturnCode(customer, "COD");
        addCartItem(customer, variant.getId(), 1);
        String cancelCode = checkoutAndReturnCode(customer, "COD");

        // Admin filter by q (code) & paymentMethod & status
        mockMvc.perform(get(ADMIN_ORDERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .param("status", "CONFIRMED")
                        .param("paymentMethod", "COD")
                        .param("q", codCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value(codCode));

        mockMvc.perform(get(ADMIN_ORDERS_ENDPOINT + "/" + codCode)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value(codCode))
                .andExpect(jsonPath("$.data.items.length()").value(1));

        // Invalid transition: CONFIRMED -> COMPLETED -> 409 CONFLICT
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + codCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Valid warehouse workflow: CONFIRMED -> PROCESSING -> READY_FOR_SHIPPING
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + codCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "PROCESSING"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSING"));

        // Invalid skip: PROCESSING -> SHIPPING -> 409 CONFLICT
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + codCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "SHIPPING"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + codCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "READY_FOR_SHIPPING"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("READY_FOR_SHIPPING"))
                .andExpect(jsonPath("$.data.canCancel").value(false));

        // Customer cannot self-cancel once READY_FOR_SHIPPING
        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + codCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // SALES cannot mark SHIPPING or COMPLETED via admin endpoint -> 403 FORBIDDEN
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + codCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "SHIPPING"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // SHIPPER accepts order -> SHIPPING, then completes -> COMPLETED with COD settlement
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + codCode + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHIPPING"))
                .andExpect(jsonPath("$.data.canCancel").value(false))
                .andExpect(jsonPath("$.data.shipperId").value(shipper.user().getId()))
                .andExpect(jsonPath("$.data.shipperName").value(shipper.user().getFullName()))
                .andExpect(jsonPath("$.data.shipperAssignedAt").isNotEmpty());

        // SALES still cannot mark COMPLETED -> 403 FORBIDDEN
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + codCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + codCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.data.latestPaymentTxnRef").value("COD-" + codCode))
                .andExpect(jsonPath("$.data.latestPaymentStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.data.deliveredAt").isNotEmpty());

        Order completedOrder = orderRepository.findByCode(codCode).orElseThrow();
        assertThat(completedOrder.getShipperId()).isEqualTo(shipper.user().getId());
        assertThat(completedOrder.getShipperAssignedAt()).isNotNull();
        assertThat(completedOrder.getDeliveredAt()).isNotNull();

        List<Payment> payments = paymentRepository.findByOrderIdOrderByCreatedAtDesc(completedOrder.getId());
        assertThat(payments).hasSize(1);
        Payment codPayment = payments.get(0);
        assertThat(codPayment.getPaymentType()).isEqualTo(PaymentType.ORDER_FULL);
        assertThat(codPayment.getProvider()).isEqualTo(PaymentProvider.COD);
        assertThat(codPayment.getTxnRef()).isEqualTo("COD-" + codCode);
        assertThat(codPayment.getAmount()).isEqualTo(completedOrder.getTotal());
        assertThat(codPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(codPayment.getPaidAt()).isNotNull();

        // Admin cancel restores stock
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + cancelCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CANCELLED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("FAILED"));

        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(4);
    }

    @Test
    void shipperOrdersWorkflow_enforcesRbacNotificationsOwnershipAndConcurrentAccept() throws Exception {
        TestUser customer = createTestUser("shipper.cust", UserRole.CUSTOMER);
        TestUser sales = createTestUser("shipper.sales", UserRole.SALES);
        TestUser groomer = createTestUser("shipper.groomer", UserRole.GROOMER);
        TestUser shipper1 = createTestUser("shipper.one", UserRole.SHIPPER);
        TestUser shipper2 = createTestUser("shipper.two", UserRole.SHIPPER);
        TestUser lockedShipper = createTestUser("shipper.locked", UserRole.SHIPPER, UserStatus.LOCKED);
        TestUser admin = createTestUser("shipper.admin", UserRole.ADMIN);

        // RBAC checks on /api/v1/shipper/orders/**
        mockMvc.perform(get(SHIPPER_ORDERS_ENDPOINT))
                .andExpect(status().isUnauthorized());
        for (TestUser forbiddenUser : List.of(customer, groomer, sales)) {
            mockMvc.perform(get(SHIPPER_ORDERS_ENDPOINT)
                            .header(HttpHeaders.AUTHORIZATION, bearer(forbiddenUser)))
                    .andExpect(status().isForbidden());
        }

        // Invalid scope -> 400 VALIDATION_ERROR
        mockMvc.perform(get(SHIPPER_ORDERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1))
                        .param("scope", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        Product product = createTestProduct("Mochi Harness", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Size M", 220_000L, 10);

        addCartItem(customer, variant.getId(), 1);
        String firstCode = checkoutAndReturnCode(customer, "COD");
        addCartItem(customer, variant.getId(), 1);
        String secondCode = checkoutAndReturnCode(customer, "COD");

        // Advance both orders to READY_FOR_SHIPPING
        for (String code : List.of(firstCode, secondCode)) {
            mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + code + "/status")
                            .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", "PROCESSING"))))
                    .andExpect(status().isOk());
            mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + code + "/status")
                            .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", "READY_FOR_SHIPPING"))))
                    .andExpect(status().isOk());
        }

        // Active shippers receive notifications; locked shipper does not
        List<Notification> shipper1Notifications = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(shipper1.user().getId(), PageRequest.of(0, 10))
                .getContent();
        assertThat(shipper1Notifications).hasSize(2);
        assertThat(shipper1Notifications).allSatisfy(n -> {
            assertThat(n.getType()).isEqualTo(NotificationType.ORDER);
            assertThat(n.getTitle()).isEqualTo("Có đơn hàng mới chờ giao");
            assertThat(n.getLink()).startsWith("/shipper/orders?code=");
        });
        assertThat(notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(shipper2.user().getId(), PageRequest.of(0, 10))
                .getContent()).hasSize(2);
        assertThat(notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(lockedShipper.user().getId(), PageRequest.of(0, 10))
                .getContent()).isEmpty();

        // AVAILABLE scope lists oldest first and supports search q by shippingAddress/code
        mockMvc.perform(get(SHIPPER_ORDERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1))
                        .param("scope", "AVAILABLE")
                        .param("q", firstCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value(firstCode));

        mockMvc.perform(get(SHIPPER_ORDERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1))
                        .param("scope", "AVAILABLE")
                        .param("q", "123 Le Loi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].code").value(firstCode))
                .andExpect(jsonPath("$.data[1].code").value(secondCode));

        // Both shippers can inspect an unassigned READY_FOR_SHIPPING order
        mockMvc.perform(get(SHIPPER_ORDERS_ENDPOINT + "/" + firstCode)
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value(firstCode));

        // Concurrent accept on firstCode: 4 threads -> 1 succeeds (200), 3 get 409 CONFLICT
        List<TestUser> racers = List.of(shipper1, shipper2, shipper1, shipper2);
        CountDownLatch readyLatch = new CountDownLatch(racers.size());
        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(racers.size());
        List<Integer> acceptStatuses = new ArrayList<>();
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (TestUser racer : racers) {
                futures.add(executor.submit(() -> {
                    readyLatch.countDown();
                    assertThat(startLatch.await(10, TimeUnit.SECONDS)).isTrue();
                    return mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + firstCode + "/accept")
                                    .header(HttpHeaders.AUTHORIZATION, bearer(racer)))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                }));
            }
            assertThat(readyLatch.await(10, TimeUnit.SECONDS)).isTrue();
            startLatch.countDown();
            for (Future<Integer> future : futures) {
                acceptStatuses.add(future.get(15, TimeUnit.SECONDS));
            }
        } finally {
            executor.shutdownNow();
        }
        assertThat(acceptStatuses.stream().filter(s -> s == 200).count()).isEqualTo(1);
        assertThat(acceptStatuses.stream().filter(s -> s == 409).count()).isEqualTo(3);

        // Determine winner & non-winner for remaining ownership checks
        Order claimedFirst = orderRepository.findByCode(firstCode).orElseThrow();
        TestUser winner = claimedFirst.getShipperId().equals(shipper1.user().getId()) ? shipper1 : shipper2;
        TestUser otherShipper = winner == shipper1 ? shipper2 : shipper1;

        // Duplicate accept by winner also -> 409 CONFLICT
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + firstCode + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(winner)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Other shipper cannot view or complete claimed order -> 403 FORBIDDEN; ADMIN can view
        mockMvc.perform(get(SHIPPER_ORDERS_ENDPOINT + "/" + firstCode)
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherShipper)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        mockMvc.perform(get(SHIPPER_ORDERS_ENDPOINT + "/" + firstCode)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shipperId").value(winner.user().getId()))
                .andExpect(jsonPath("$.data.shipperName").value(winner.user().getFullName()));
        mockMvc.perform(get("/api/v1/orders/" + firstCode)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shipperName").value(winner.user().getFullName()))
                .andExpect(jsonPath("$.data.shipperPhone").value(winner.user().getPhone()));
        mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("Đơn hàng đang giao"))
                .andExpect(jsonPath("$.data[0].content").value(org.hamcrest.Matchers.containsString(winner.user().getFullName())));
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + firstCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherShipper)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // MINE scope returns only winner's orders
        mockMvc.perform(get(SHIPPER_ORDERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(winner))
                        .param("scope", "MINE")
                        .param("status", "SHIPPING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value(firstCode))
                .andExpect(jsonPath("$.data[0].shipperId").value(winner.user().getId()));
        mockMvc.perform(get(SHIPPER_ORDERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherShipper))
                        .param("scope", "MINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Winner completes order -> 200; duplicate complete -> 409
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + firstCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(winner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"));
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + firstCode + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(winner)))
                .andExpect(status().isConflict());

        // ADMIN can manually transition secondCode READY_FOR_SHIPPING -> SHIPPING -> COMPLETED
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + secondCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "SHIPPING"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHIPPING"))
                .andExpect(jsonPath("$.data.shipperAssignedAt").isNotEmpty());
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + secondCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.data.deliveredAt").isNotEmpty());
    }

    @Test
    void deliveryFailedWorkflow_supportsShipperFailRedeliverAdminSalesCancelRefundAndRbac() throws Exception {
        TestUser customer = createTestUser("dfail.cust", UserRole.CUSTOMER);
        TestUser sales = createTestUser("dfail.sales", UserRole.SALES);
        TestUser admin = createTestUser("dfail.admin", UserRole.ADMIN);
        TestUser lockedSales = createTestUser("dfail.lockedsales", UserRole.SALES, UserStatus.LOCKED);
        TestUser shipper1 = createTestUser("dfail.shipper1", UserRole.SHIPPER);
        TestUser shipper2 = createTestUser("dfail.shipper2", UserRole.SHIPPER);
        shipper1.user().setPhone("0908887776");
        userRepository.saveAndFlush(shipper1.user());

        Product product = createTestProduct("Mochi Smart Feeder", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "2L", 600_000L, 5);

        // Create a paid PayOS order and advance to SHIPPING via shipper1
        addCartItem(customer, variant.getId(), 2);
        String orderCode = checkoutAndReturnCode(customer, "PAYOS");
        Order order = orderRepository.findByCode(orderCode).orElseThrow();
        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaymentStatus(OrderPaymentStatus.PAID);
        orderRepository.saveAndFlush(order);

        Payment paidPayment = new Payment();
        paidPayment.setOrderId(order.getId());
        paidPayment.setOrderCode(order.getCode());
        paidPayment.setUserId(order.getUserId());
        paidPayment.setPaymentType(PaymentType.ORDER_FULL);
        paidPayment.setProvider(PaymentProvider.PAYOS);
        paidPayment.setTxnRef("PAYOS-DFAIL-" + System.nanoTime());
        paidPayment.setAmount(order.getTotal());
        paidPayment.setStatus(PaymentStatus.SUCCESS);
        paidPayment.setPaidAt(Instant.now());
        paidPayment = paymentRepository.saveAndFlush(paidPayment);

        for (String nextStatus : List.of("PROCESSING", "READY_FOR_SHIPPING")) {
            mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + orderCode + "/status")
                            .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", nextStatus))))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHIPPING"));

        // Blank reason -> 400 VALIDATION_ERROR
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/fail")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "   "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Non-owning shipper cannot fail -> 403 FORBIDDEN
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/fail")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Khách không nghe máy"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // Owning shipper reports delivery failure -> 200 OK
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/fail")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "  Khách hẹn giao lại ngày mai  "))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERY_FAILED"))
                .andExpect(jsonPath("$.data.deliveryAttemptCount").value(1))
                .andExpect(jsonPath("$.data.deliveryFailureReason").value("Khách hẹn giao lại ngày mai"))
                .andExpect(jsonPath("$.data.deliveryFailedAt").isNotEmpty());

        // Customer, active ADMIN, and active SALES receive delivery-failed notifications; locked SALES does not
        List<Notification> customerNotificationsAfterFail = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(customer.user().getId(), PageRequest.of(0, 10))
                .getContent();
        assertThat(customerNotificationsAfterFail.get(0).getTitle()).isEqualTo("Giao hàng chưa thành công");
        assertThat(customerNotificationsAfterFail.get(0).getContent()).contains("Khách hẹn giao lại ngày mai");
        assertThat(customerNotificationsAfterFail.get(0).getLink()).isEqualTo("/orders/" + orderCode);

        for (TestUser staff : List.of(admin, sales)) {
            List<Notification> staffNotifications = notificationRepository
                    .findByUserIdOrderByCreatedAtDescIdDesc(staff.user().getId(), PageRequest.of(0, 10))
                    .getContent();
            assertThat(staffNotifications).isNotEmpty();
            assertThat(staffNotifications.get(0).getType()).isEqualTo(NotificationType.ORDER);
            assertThat(staffNotifications.get(0).getTitle()).isEqualTo("Đơn hàng giao không thành công");
            assertThat(staffNotifications.get(0).getContent()).contains(orderCode, "Khách hẹn giao lại ngày mai");
            assertThat(staffNotifications.get(0).getLink()).isEqualTo("/admin/orders?code=" + orderCode);
        }
        assertThat(notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(lockedSales.user().getId(), PageRequest.of(0, 10))
                .getContent()).isEmpty();

        // SALES cannot transition DELIVERY_FAILED -> SHIPPING -> 403 FORBIDDEN
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + orderCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "SHIPPING"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // Non-owning shipper cannot redeliver -> 403 FORBIDDEN
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/redeliver")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper2)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // Owning shipper triggers redeliver -> SHIPPING again (200), customer notified with name & phone
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/redeliver")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHIPPING"))
                .andExpect(jsonPath("$.data.deliveryAttemptCount").value(1))
                .andExpect(jsonPath("$.data.shipperAssignedAt").isNotEmpty());

        List<Notification> customerNotificationsAfterRedeliver = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(customer.user().getId(), PageRequest.of(0, 10))
                .getContent();
        assertThat(customerNotificationsAfterRedeliver.get(0).getTitle()).isEqualTo("Đơn hàng đang được giao lại");
        assertThat(customerNotificationsAfterRedeliver.get(0).getContent())
                .contains(shipper1.user().getFullName(), "0908887776", orderCode);

        // Redeliver again while already SHIPPING -> 409 CONFLICT
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/redeliver")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Shipper1 reports 2nd delivery failure -> deliveryAttemptCount = 2
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/fail")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Không liên lạc được lần 2"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERY_FAILED"))
                .andExpect(jsonPath("$.data.deliveryAttemptCount").value(2))
                .andExpect(jsonPath("$.data.deliveryFailureReason").value("Không liên lạc được lần 2"));

        // SALES cancels DELIVERY_FAILED -> CANCELLED -> restores stock, marks payment REFUND_PENDING, alerts Customer + Admin
        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + orderCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CANCELLED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.data.latestPaymentStatus").value("REFUND_PENDING"))
                .andExpect(jsonPath("$.data.deliveryAttemptCount").value(2));

        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(5);
        assertThat(paymentRepository.findById(paidPayment.getId()).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.REFUND_PENDING);

        List<InventoryMovement> cancelMovements = inventoryMovementRepository
                .findByVariantIdOrderByCreatedAtDescIdDesc(variant.getId()).stream()
                .filter(m -> m.getReason() == InventoryMovementReason.CANCEL)
                .toList();
        assertThat(cancelMovements).hasSize(1);
        assertThat(cancelMovements.get(0).getDelta()).isEqualTo(2);

        List<Notification> customerAfterCancel = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(customer.user().getId(), PageRequest.of(0, 10))
                .getContent();
        assertThat(customerAfterCancel.get(0).getTitle()).isEqualTo("Đơn hàng đã bị hủy");
        assertThat(customerAfterCancel.get(0).getContent()).contains("chờ hoàn tiền");

        List<Notification> adminAfterCancel = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(admin.user().getId(), PageRequest.of(0, 10))
                .getContent();
        assertThat(adminAfterCancel.get(0).getTitle()).isEqualTo("Yêu cầu hoàn tiền đơn hàng");
        assertThat(adminAfterCancel.get(0).getContent()).contains(orderCode);
        assertThat(adminAfterCancel.get(0).getLink()).isEqualTo("/admin/orders?code=" + orderCode);

        // Also verify ADMIN can manually transition DELIVERY_FAILED -> SHIPPING keeping existing shipper
        addCartItem(customer, variant.getId(), 1);
        String adminRedeliverCode = checkoutAndReturnCode(customer, "COD");
        for (String nextStatus : List.of("PROCESSING", "READY_FOR_SHIPPING")) {
            mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + adminRedeliverCode + "/status")
                            .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", nextStatus))))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + adminRedeliverCode + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1)))
                .andExpect(status().isOk());
        Instant initialAssignedAt = orderRepository.findByCode(adminRedeliverCode).orElseThrow().getShipperAssignedAt();
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + adminRedeliverCode + "/fail")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Đổi địa chỉ"))))
                .andExpect(status().isOk());

        mockMvc.perform(put(ADMIN_ORDERS_ENDPOINT + "/" + adminRedeliverCode + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "SHIPPING"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHIPPING"))
                .andExpect(jsonPath("$.data.shipperId").value(shipper1.user().getId()))
                .andExpect(jsonPath("$.data.shipperAssignedAt").isNotEmpty());

        Order reloadedAdminRedeliver = orderRepository.findByCode(adminRedeliverCode).orElseThrow();
        assertThat(reloadedAdminRedeliver.getShipperId()).isEqualTo(shipper1.user().getId());
        assertThat(reloadedAdminRedeliver.getShipperAssignedAt()).isAfterOrEqualTo(initialAssignedAt);
    }

    @Test
    void expireOverduePendingPayosOrders_cancelsOnlyOverduePendingPayosOrdersAndRestoresStock() throws Exception {
        TestUser customer = createTestUser("order.expire", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Bed", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Beige", 300_000L, 10);

        addCartItem(customer, variant.getId(), 2);
        String overduePayosCode = checkoutAndReturnCode(customer, "PAYOS");

        addCartItem(customer, variant.getId(), 1);
        String recentPayosCode = checkoutAndReturnCode(customer, "PAYOS");

        addCartItem(customer, variant.getId(), 1);
        String overdueCodCode = checkoutAndReturnCode(customer, "COD");

        Order overduePayos = orderRepository.findByCode(overduePayosCode).orElseThrow();
        Payment pendingPayment = new Payment();
        pendingPayment.setOrderId(overduePayos.getId());
        pendingPayment.setOrderCode(overduePayos.getCode());
        pendingPayment.setUserId(overduePayos.getUserId());
        pendingPayment.setPaymentType(PaymentType.ORDER_FULL);
        pendingPayment.setProvider(PaymentProvider.PAYOS);
        pendingPayment.setTxnRef("PAYOS-PEND-" + System.nanoTime());
        pendingPayment.setAmount(overduePayos.getTotal());
        pendingPayment.setStatus(PaymentStatus.PENDING);
        pendingPayment = paymentRepository.saveAndFlush(pendingPayment);

        Instant thirtyFiveMinutesAgo = Instant.now().minus(35, ChronoUnit.MINUTES);
        jdbcTemplate.update("UPDATE orders SET created_at = ? WHERE code = ?", Timestamp.from(thirtyFiveMinutesAgo), overduePayosCode);
        jdbcTemplate.update("UPDATE orders SET created_at = ? WHERE code = ?", Timestamp.from(thirtyFiveMinutesAgo), overdueCodCode);

        orderService.expireOverduePendingPayosOrders(Instant.now().minus(30, ChronoUnit.MINUTES));

        Order expiredReloaded = orderRepository.findByCode(overduePayosCode).orElseThrow();
        assertThat(expiredReloaded.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(expiredReloaded.getPaymentStatus()).isEqualTo(OrderPaymentStatus.FAILED);
        assertThat(paymentRepository.findById(pendingPayment.getId()).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.FAILED);

        assertThat(orderRepository.findByCode(recentPayosCode).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(orderRepository.findByCode(overdueCodCode).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.CONFIRMED);

        // 10 - 2 - 1 - 1 + 2 = 8
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(8);

        List<InventoryMovement> cancelMovements = inventoryMovementRepository
                .findByVariantIdOrderByCreatedAtDescIdDesc(variant.getId()).stream()
                .filter(m -> m.getReason() == InventoryMovementReason.CANCEL)
                .toList();
        assertThat(cancelMovements).hasSize(1);
        assertThat(cancelMovements.get(0).getDelta()).isEqualTo(2);
        assertThat(cancelMovements.get(0).getRefId()).isEqualTo(expiredReloaded.getId());
        assertThat(cancelMovements.get(0).getCreatedByUserId()).isNull();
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

    private String checkoutAndReturnCode(TestUser customer, String paymentMethod) throws Exception {
        MvcResult result = mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Khach Hang",
                                "receiverPhone", "0901234567",
                                "shippingAddress", "123 Le Loi, Q1, TP.HCM",
                                "paymentMethod", paymentMethod
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return readData(result).path("code").asText();
    }

    @Test
    void posCheckout_cashAndBankTransfer_andRbAcEnforcement() throws Exception {
        TestUser sales = createTestUser("pos.sales", UserRole.SALES);
        TestUser customer = createTestUser("pos.cust", UserRole.CUSTOMER);
        TestUser groomer = createTestUser("pos.groomer", UserRole.GROOMER);
        TestUser shipper = createTestUser("pos.shipper", UserRole.SHIPPER);

        Product product = createTestProduct("Hat Mochi POS", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Goi 1kg", 150_000L, 10);

        String posBodyCash = objectMapper.writeValueAsString(Map.of(
                "items", List.of(Map.of("variantId", variant.getId(), "quantity", 2)),
                "paymentMethod", "CASH",
                "customerName", "Nguyen Van Mua Quay",
                "customerPhone", "0905123456"
        ));

        // CUSTOMER, GROOMER, SHIPPER forbidden from POS counter endpoint
        mockMvc.perform(post(ADMIN_ORDERS_ENDPOINT + "/pos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(posBodyCash))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(ADMIN_ORDERS_ENDPOINT + "/pos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(groomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(posBodyCash))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(ADMIN_ORDERS_ENDPOINT + "/pos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(posBodyCash))
                .andExpect(status().isForbidden());

        // SALES creates CASH POS order -> immediate COMPLETED & PAID, stock 10 -> 8
        MvcResult cashResult = mockMvc.perform(post(ADMIN_ORDERS_ENDPOINT + "/pos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(posBodyCash))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.order.orderChannel").value("POS"))
                .andExpect(jsonPath("$.data.order.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.order.paymentMethod").value("CASH"))
                .andExpect(jsonPath("$.data.order.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.data.order.total").value(300_000))
                .andReturn();
        String cashOrderCode = readData(cashResult).path("order").path("code").asText();
        Order savedCashOrder = orderRepository.findByCode(cashOrderCode).orElseThrow();
        assertThat(savedCashOrder.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(8);

        // SALES creates PAYOS (bank transfer) POS order -> PENDING_PAYMENT, stock 8 -> 6
        String posBodyTransfer = objectMapper.writeValueAsString(Map.of(
                "items", List.of(Map.of("variantId", variant.getId(), "quantity", 2)),
                "paymentMethod", "PAYOS"
        ));
        MvcResult transferResult = mockMvc.perform(post(ADMIN_ORDERS_ENDPOINT + "/pos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(posBodyTransfer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.order.orderChannel").value("POS"))
                .andExpect(jsonPath("$.data.order.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.data.order.paymentMethod").value("PAYOS"))
                .andExpect(jsonPath("$.data.order.paymentStatus").value("PENDING"))
                .andReturn();
        String transferOrderCode = readData(transferResult).path("order").path("code").asText();
        assertThat(orderRepository.findByCode(transferOrderCode)).isPresent();
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(6);

        // Confirm bank transfer at counter -> COMPLETED & PAID
        mockMvc.perform(post(ADMIN_ORDERS_ENDPOINT + "/" + transferOrderCode + "/confirm-pos-transfer")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"));

        // SALES creates another PAYOS POS order and cancels before transfer -> CANCELLED & stock restored 6 -> 5 -> 6
        String posBodyCancel = objectMapper.writeValueAsString(Map.of(
                "items", List.of(Map.of("variantId", variant.getId(), "quantity", 1)),
                "paymentMethod", "PAYOS"
        ));
        MvcResult cancelResult = mockMvc.perform(post(ADMIN_ORDERS_ENDPOINT + "/pos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(posBodyCancel))
                .andExpect(status().isCreated())
                .andReturn();
        String cancelOrderCode = readData(cancelResult).path("order").path("code").asText();
        assertThat(orderRepository.findByCode(cancelOrderCode)).isPresent();
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(5);

        mockMvc.perform(post(ADMIN_ORDERS_ENDPOINT + "/" + cancelOrderCode + "/cancel-pos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(6);
    }

    @Test
    void checkout_stacksOrderAndShippingVouchersReleasesBothOnCancelAndSavesShipperRoad() throws Exception {
        TestUser customer = createTestUser("dualv.cust", UserRole.CUSTOMER);
        TestUser shipper = createTestUser("dualv.shipper", UserRole.SHIPPER);
        TestUser admin = createTestUser("dualv.admin", UserRole.ADMIN);

        Product product = createTestProduct("Hạt dinh dưỡng Mochi", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "1.5kg", 300_000L, 5);
        addCartItem(customer, variant.getId(), 1);

        Instant now = Instant.now();
        Voucher orderVoucher = new Voucher();
        orderVoucher.setCode("ORDER50K");
        orderVoucher.setName("Giảm 50k đơn hàng");
        orderVoucher.setVoucherScope(VoucherScope.ORDER);
        orderVoucher.setDiscountType(VoucherDiscountType.FIXED);
        orderVoucher.setDiscountValue(50_000L);
        orderVoucher.setMinOrderAmount(200_000L);
        orderVoucher.setUsageLimit(5);
        orderVoucher.setUsedCount(0);
        orderVoucher.setStartsAt(now.minus(1, ChronoUnit.HOURS));
        orderVoucher.setEndsAt(now.plus(7, ChronoUnit.DAYS));
        orderVoucher.setActive(true);
        orderVoucher = voucherRepository.saveAndFlush(orderVoucher);
        createdVoucherIds.add(orderVoucher.getId());

        Voucher shipVoucher = new Voucher();
        shipVoucher.setCode("FREESHIPALL");
        shipVoucher.setName("Miễn phí vận chuyển");
        shipVoucher.setVoucherScope(VoucherScope.SHIPPING);
        shipVoucher.setDiscountType(VoucherDiscountType.FREE_SHIP);
        shipVoucher.setDiscountValue(0L);
        shipVoucher.setMinOrderAmount(200_000L);
        shipVoucher.setUsageLimit(5);
        shipVoucher.setUsedCount(0);
        shipVoucher.setStartsAt(now.minus(1, ChronoUnit.HOURS));
        shipVoucher.setEndsAt(now.plus(7, ChronoUnit.DAYS));
        shipVoucher.setActive(true);
        shipVoucher = voucherRepository.saveAndFlush(shipVoucher);
        createdVoucherIds.add(shipVoucher.getId());

        // Passing shipping voucher in order voucherCode slot -> 400 VALIDATION_ERROR
        mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Khách Dual",
                                "receiverPhone", "0905556667",
                                "shippingAddress", "12 Nguyễn Huệ, Quận 1, TP.HCM",
                                "paymentMethod", "COD",
                                "voucherCode", "FREESHIPALL"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Checkout with BOTH ORDER50K + FREESHIPALL (subtotal=300k, shippingFee=30k -> discount=50k, shippingDiscount=30k -> total=250k)
        MvcResult checkoutResult = mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Khách Dual",
                                "receiverPhone", "0905556667",
                                "shippingAddress", "12 Nguyễn Huệ, Quận 1, TP.HCM",
                                "paymentMethod", "COD",
                                "voucherCode", "ORDER50K",
                                "shippingVoucherCode", "FREESHIPALL"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.subtotal").value(300_000L))
                .andExpect(jsonPath("$.data.shippingFee").value(30_000L))
                .andExpect(jsonPath("$.data.discount").value(50_000L))
                .andExpect(jsonPath("$.data.shippingDiscount").value(30_000L))
                .andExpect(jsonPath("$.data.voucherCode").value("ORDER50K"))
                .andExpect(jsonPath("$.data.shippingVoucherCode").value("FREESHIPALL"))
                .andExpect(jsonPath("$.data.total").value(250_000L))
                .andReturn();

        String orderCode = readData(checkoutResult).path("code").asText();
        assertThat(voucherRepository.findById(orderVoucher.getId()).orElseThrow().getUsedCount()).isEqualTo(1);
        assertThat(voucherRepository.findById(shipVoucher.getId()).orElseThrow().getUsedCount()).isEqualTo(1);

        // Advance order to READY_FOR_SHIPPING, shipper accepts and updates GPS + currentRoad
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
        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper)))
                .andExpect(status().isOk());

        mockMvc.perform(post(SHIPPER_ORDERS_ENDPOINT + "/" + orderCode + "/location")
                        .header(HttpHeaders.AUTHORIZATION, bearer(shipper))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "latitude", 10.776889,
                                "longitude", 106.700806,
                                "currentRoad", "Đường Lê Lợi, Phường Bến Nghé, Quận 1"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shipperCurrentRoad").value("Đường Lê Lợi, Phường Bến Nghé, Quận 1"));

        // Second order using same vouchers then cancelled -> both voucher counts restored
        addCartItem(customer, variant.getId(), 1);
        MvcResult cancelCheckout = mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Khách Hủy",
                                "receiverPhone", "0905556668",
                                "shippingAddress", "14 Lê Lợi, Quận 1, TP.HCM",
                                "paymentMethod", "COD",
                                "voucherCode", "ORDER50K",
                                "shippingVoucherCode", "FREESHIPALL"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String cancelCode = readData(cancelCheckout).path("code").asText();
        assertThat(voucherRepository.findById(orderVoucher.getId()).orElseThrow().getUsedCount()).isEqualTo(2);
        assertThat(voucherRepository.findById(shipVoucher.getId()).orElseThrow().getUsedCount()).isEqualTo(2);

        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + cancelCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
        assertThat(voucherRepository.findById(orderVoucher.getId()).orElseThrow().getUsedCount()).isEqualTo(1);
        assertThat(voucherRepository.findById(shipVoucher.getId()).orElseThrow().getUsedCount()).isEqualTo(1);
    }

    private Address createAddress(User user, String receiverName, String phone) {
        Address address = new Address();
        address.setUser(user);
        address.setReceiverName(receiverName);
        address.setPhone(phone);
        address.setStreet("45 Nguyen Hue");
        address.setWard("Ben Nghe");
        address.setDistrict("District 1");
        address.setProvince("Ho Chi Minh City");
        address.setDefault(true);
        return addressRepository.saveAndFlush(address);
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private String bearer(TestUser testUser) {
        return "Bearer " + testUser.accessToken();
    }

    private TestUser createTestUser(String prefix, UserRole role) {
        return createTestUser(prefix, role, UserStatus.ACTIVE);
    }

    private TestUser createTestUser(String prefix, UserRole role, UserStatus status) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = new User();
        user.setEmail(prefix + "." + suffix + "@petcare.local");
        user.setPasswordHash(passwordEncoder.encode("Password@123"));
        user.setFullName("Test " + prefix);
        user.setRole(role);
        user.setStatus(status);
        User saved = userRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        String accessToken = jwtService.generateAccessToken(saved);
        return new TestUser(saved, accessToken);
    }

    @Test
    void checkout_withBossAndSenNameTag_persistsTagDetailsAndAddsFee() throws Exception {
        TestUser customer = createTestUser("order.nametag", UserRole.CUSTOMER);
        Product product = createTestProduct("Hạt dinh dưỡng cho Boss", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Gói 1.5kg", 200_000L, 10);
        addCartItem(customer, variant.getId(), 1);

        // Missing boss name when BOSS selected -> 400 VALIDATION_ERROR
        mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Sen Minh",
                                "receiverPhone", "0901234567",
                                "shippingAddress", "12 Nguyễn Huệ, Quận 1, TP.HCM",
                                "paymentMethod", "COD",
                                "nameTagType", "BOSS",
                                "nameTagBossName", "   "
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Valid BOTH name tag -> 201 CREATED with 69_000 VND add-on fee
        mockMvc.perform(post(ORDERS_ENDPOINT + "/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "Sen Minh",
                                "receiverPhone", "0901234567",
                                "shippingAddress", "12 Nguyễn Huệ, Quận 1, TP.HCM",
                                "paymentMethod", "COD",
                                "nameTagType", "BOTH",
                                "nameTagBossName", "Mochi",
                                "nameTagSenName", "Minh Trí"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.nameTagType").value("BOTH"))
                .andExpect(jsonPath("$.data.nameTagBossName").value("Mochi"))
                .andExpect(jsonPath("$.data.nameTagSenName").value("Minh Trí"))
                .andExpect(jsonPath("$.data.nameTagFee").value(69_000))
                .andExpect(jsonPath("$.data.total").value(299_000));
    }

    private Product createTestProduct(String name, ProductStatus status, Instant deletedAt) {
        Category category = categoryRepository.findAllByOrderByIdAsc().stream()
                .findFirst()
                .orElseThrow();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Product product = new Product();
        product.setCategory(category);
        product.setName(name);
        product.setSlug("test-order-" + suffix);
        product.setDescription("Test product for order integration tests");
        product.setTargetSpecies(TargetSpecies.DOG);
        product.setTargetAgeGroup(TargetAgeGroup.ALL);
        product.setConsumable(true);
        product.setStatus(status);
        product.setDeletedAt(deletedAt);
        Product saved = productRepository.saveAndFlush(product);
        createdProductIds.add(saved.getId());
        return saved;
    }

    private ProductVariant createVariant(Product product, String name, long price, int stockQty) {
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setName(name);
        variant.setSku("SKU-ORD-" + suffix);
        variant.setPrice(price);
        variant.setStockQty(stockQty);
        return productVariantRepository.saveAndFlush(variant);
    }

    private static String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private record TestUser(User user, String accessToken) {
    }

    private record CheckoutAttempt(int status, String errorCode) {
    }
}
