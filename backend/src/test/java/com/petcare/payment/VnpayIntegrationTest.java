package com.petcare.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import com.petcare.order.domain.Order;
import com.petcare.order.domain.OrderPaymentStatus;
import com.petcare.order.domain.OrderStatus;
import com.petcare.order.dto.OrderDetailResponse;
import com.petcare.order.repository.OrderRepository;
import com.petcare.order.service.OrderService;
import com.petcare.payment.domain.Payment;
import com.petcare.payment.domain.PaymentProvider;
import com.petcare.payment.domain.PaymentStatus;
import com.petcare.payment.domain.PaymentType;
import com.petcare.payment.dto.VnpayIpnResponse;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.payment.service.PaymentService;
import com.petcare.payment.service.VnpayService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@AutoConfigureMockMvc
class VnpayIntegrationTest extends AbstractIntegrationTest {

    private static final String CART_ITEMS_ENDPOINT = "/api/v1/cart/items";
    private static final String ORDERS_ENDPOINT = "/api/v1/orders";
    private static final String PAYMENTS_ENDPOINT = "/api/v1/payments";
    private static final String ADMIN_PAYMENTS_ENDPOINT = "/api/v1/admin/payments";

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
    private InventoryMovementRepository inventoryMovementRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private VnpayService vnpayService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();

    @AfterEach
    void cleanUpTestData() {
        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            Object[] args = createdUserIds.toArray();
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
    }

    @Test
    void createVnpayPayment_createsPendingPaymentWithValidSignedUrlAndEnforcesAuthorizationAndState() throws Exception {
        TestUser owner = createTestUser("vnpay.owner", UserRole.CUSTOMER);
        TestUser otherCustomer = createTestUser("vnpay.other", UserRole.CUSTOMER);
        TestUser sales = createTestUser("vnpay.sales", UserRole.SALES);

        Product product = createTestProduct("Mochi VNPay Kibble", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "1.5kg", 200_000L, 10);

        addCartItem(owner, variant.getId(), 1); // 200k + 30k shipping = 230k
        String vnpayOrderCode = checkoutAndReturnCode(owner, "VNPAY");

        MvcResult createResult = mockMvc.perform(post(PAYMENTS_ENDPOINT + "/vnpay/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", vnpayOrderCode))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.paymentUrl").isNotEmpty())
                .andExpect(jsonPath("$.data.txnRef").isNotEmpty())
                .andExpect(jsonPath("$.data.amount").value(230_000))
                .andExpect(jsonPath("$.data.orderCode").value(vnpayOrderCode))
                .andReturn();

        JsonNode data = readData(createResult);
        String paymentUrl = data.path("paymentUrl").asText();
        String firstTxnRef = data.path("txnRef").asText();

        Map<String, String> urlParams = parseQueryParams(paymentUrl);
        assertThat(urlParams.get("vnp_Amount")).isEqualTo("23000000");
        assertThat(urlParams.get("vnp_TxnRef")).isEqualTo(firstTxnRef);
        assertThat(urlParams.get("vnp_SecureHash")).isNotBlank();
        assertThat(vnpayService.verifySignature(urlParams)).isTrue();

        Payment firstPayment = paymentRepository.findByTxnRef(firstTxnRef).orElseThrow();
        assertThat(firstPayment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(firstPayment.getPaymentType()).isEqualTo(PaymentType.ORDER_FULL);
        assertThat(firstPayment.getProvider()).isEqualTo(PaymentProvider.VNPAY);
        assertThat(firstPayment.getAmount()).isEqualTo(230_000L);

        // Retrying create marks previous PENDING payment FAILED and creates a fresh PENDING one
        MvcResult retryResult = mockMvc.perform(post(PAYMENTS_ENDPOINT + "/vnpay/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", vnpayOrderCode))))
                .andExpect(status().isCreated())
                .andReturn();
        String secondTxnRef = readData(retryResult).path("txnRef").asText();
        assertThat(secondTxnRef).isNotEqualTo(firstTxnRef);
        assertThat(paymentRepository.findByTxnRef(firstTxnRef).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.FAILED);
        assertThat(paymentRepository.findByTxnRef(secondTxnRef).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.PENDING);

        // Foreign customer -> 404
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/vnpay/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherCustomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", vnpayOrderCode))))
                .andExpect(status().isNotFound());

        // Non-CUSTOMER role -> 403
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/vnpay/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", vnpayOrderCode))))
                .andExpect(status().isForbidden());

        // COD order -> 409 CONFLICT
        addCartItem(owner, variant.getId(), 1);
        String codOrderCode = checkoutAndReturnCode(owner, "COD");
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/vnpay/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", codOrderCode))))
                .andExpect(status().isConflict());

        // Cancelled (non-PENDING_PAYMENT) VNPay order -> 409 CONFLICT
        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + vnpayOrderCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isOk());
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/vnpay/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", vnpayOrderCode))))
                .andExpect(status().isConflict());
    }

    @Test
    void vnpayReturn_isPublicVerifiesSignatureAndDoesNotMutateDatabase() throws Exception {
        TestUser owner = createTestUser("vnpay.ret", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Return Toy", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Standard", 150_000L, 6);

        addCartItem(owner, variant.getId(), 1); // 150k + 30k = 180k
        String orderCode = checkoutAndReturnCode(owner, "VNPAY");
        String txnRef = createVnpayTxnRef(owner, orderCode);

        Map<String, String> signedReturn = vnpayService.signParams(Map.of(
                "vnp_TmnCode", "TESTTMN1",
                "vnp_Amount", "18000000",
                "vnp_TxnRef", txnRef,
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00",
                "vnp_OrderInfo", "Thanh toan don hang " + orderCode
        ));

        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/return"), signedReturn))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.success").value(true))
                .andExpect(jsonPath("$.data.orderCode").value(orderCode))
                .andExpect(jsonPath("$.data.txnRef").value(txnRef))
                .andExpect(jsonPath("$.data.amount").value(180_000))
                .andExpect(jsonPath("$.data.responseCode").value("00"));

        // Tampered hash -> verified = false, success = false
        Map<String, String> tampered = new LinkedHashMap<>(signedReturn);
        tampered.put("vnp_Amount", "100000");
        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/return"), tampered))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verified").value(false))
                .andExpect(jsonPath("$.data.success").value(false));

        // Signed failed return -> verified = true, success = false
        Map<String, String> signedFailedReturn = vnpayService.signParams(Map.of(
                "vnp_TmnCode", "TESTTMN1",
                "vnp_Amount", "18000000",
                "vnp_TxnRef", txnRef,
                "vnp_ResponseCode", "24",
                "vnp_TransactionStatus", "02"
        ));
        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/return"), signedFailedReturn))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.success").value(false))
                .andExpect(jsonPath("$.data.responseCode").value("24"));

        // Return URL MUST NOT mutate Order or Payment
        Order unchangedOrder = orderRepository.findByCode(orderCode).orElseThrow();
        Payment unchangedPayment = paymentRepository.findByTxnRef(txnRef).orElseThrow();
        assertThat(unchangedOrder.getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(unchangedOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PENDING);
        assertThat(unchangedPayment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(unchangedPayment.getPaidAt()).isNull();
    }

    @Test
    void vnpayIpn_validatesSignatureTxnRefAmountAndIsIdempotentOnSuccess() throws Exception {
        TestUser owner = createTestUser("vnpay.ipn.ok", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi IPN Treats", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Pack", 550_000L, 8);

        addCartItem(owner, variant.getId(), 1); // 550k >= 500k -> shipping = 0, total = 550k
        String orderCode = checkoutAndReturnCode(owner, "VNPAY");
        String txnRef = createVnpayTxnRef(owner, orderCode);

        // 1. Invalid signature -> RspCode = "97"
        Map<String, String> badSignature = new LinkedHashMap<>();
        badSignature.put("vnp_TxnRef", txnRef);
        badSignature.put("vnp_Amount", "55000000");
        badSignature.put("vnp_ResponseCode", "00");
        badSignature.put("vnp_TransactionStatus", "00");
        badSignature.put("vnp_SecureHash", "0000deadbeef");

        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/ipn"), badSignature))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("97"))
                .andExpect(jsonPath("$.success").doesNotExist());

        // 2. Unknown txnRef -> RspCode = "01"
        Map<String, String> unknownTxn = vnpayService.signParams(Map.of(
                "vnp_TxnRef", "VNP-DOES-NOT-EXIST",
                "vnp_Amount", "55000000",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00"
        ));
        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/ipn"), unknownTxn))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("01"));

        // 3. Amount mismatch -> RspCode = "04"
        Map<String, String> wrongAmount = vnpayService.signParams(Map.of(
                "vnp_TxnRef", txnRef,
                "vnp_Amount", "10000000",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00"
        ));
        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/ipn"), wrongAmount))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("04"));

        // 4. Valid success IPN -> RspCode = "00" + CONFIRMED + PAID + SUCCESS + rawResponse
        Map<String, String> validSuccess = vnpayService.signParams(Map.of(
                "vnp_TmnCode", "TESTTMN1",
                "vnp_TxnRef", txnRef,
                "vnp_Amount", "55000000",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00",
                "vnp_TransactionNo", "14599999"
        ));
        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/ipn"), validSuccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("00"))
                .andExpect(jsonPath("$.Message").value("Confirm Success"));

        Order confirmedOrder = orderRepository.findByCode(orderCode).orElseThrow();
        Payment succeededPayment = paymentRepository.findByTxnRef(txnRef).orElseThrow();
        assertThat(confirmedOrder.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(confirmedOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
        assertThat(succeededPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(succeededPayment.getPaidAt()).isNotNull();
        assertThat(succeededPayment.getRawResponse()).contains("14599999");

        Instant firstPaidAt = succeededPayment.getPaidAt();

        // 5. Replayed/duplicate IPN -> RspCode = "02" and no second mutation
        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/ipn"), validSuccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("02"))
                .andExpect(jsonPath("$.Message").value("Order already confirmed"));

        assertThat(paymentRepository.findByTxnRef(txnRef).orElseThrow().getPaidAt()).isEqualTo(firstPaidAt);
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(7);
    }

    @Test
    void vnpayIpn_failedPaymentCancelsOrderRestoresStockAndRecordsCancelMovement() throws Exception {
        TestUser owner = createTestUser("vnpay.ipn.fail", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Failed Bed", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Large", 300_000L, 5);

        addCartItem(owner, variant.getId(), 2); // 600k -> free shipping, stock becomes 3
        String orderCode = checkoutAndReturnCode(owner, "VNPAY");
        String txnRef = createVnpayTxnRef(owner, orderCode);

        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(3);

        Map<String, String> failedIpn = vnpayService.signParams(Map.of(
                "vnp_TmnCode", "TESTTMN1",
                "vnp_TxnRef", txnRef,
                "vnp_Amount", "60000000",
                "vnp_ResponseCode", "24",
                "vnp_TransactionStatus", "02"
        ));

        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/ipn"), failedIpn))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("00"));

        Order cancelledOrder = orderRepository.findByCode(orderCode).orElseThrow();
        Payment failedPayment = paymentRepository.findByTxnRef(txnRef).orElseThrow();
        assertThat(cancelledOrder.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelledOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.FAILED);
        assertThat(failedPayment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(failedPayment.getRawResponse()).contains("\"24\"");

        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(5);

        List<InventoryMovement> cancelMovements = inventoryMovementRepository
                .findByVariantIdOrderByCreatedAtDescIdDesc(variant.getId()).stream()
                .filter(m -> m.getReason() == InventoryMovementReason.CANCEL)
                .toList();
        assertThat(cancelMovements).hasSize(1);
        assertThat(cancelMovements.get(0).getDelta()).isEqualTo(2);
        assertThat(cancelMovements.get(0).getRefId()).isEqualTo(cancelledOrder.getId());

        // Replaying failed IPN must be idempotent (02) without double-restoring stock
        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/ipn"), failedIpn))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("02"));
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(5);
    }

    @Test
    void getPayment_allowsOwnerAdminSalesAndRejectsOtherCustomer() throws Exception {
        TestUser owner = createTestUser("vnpay.get.owner", UserRole.CUSTOMER);
        TestUser stranger = createTestUser("vnpay.get.stranger", UserRole.CUSTOMER);
        TestUser sales = createTestUser("vnpay.get.sales", UserRole.SALES);
        TestUser admin = createTestUser("vnpay.get.admin", UserRole.ADMIN);

        Product product = createTestProduct("Mochi Collar", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Small", 100_000L, 4);
        addCartItem(owner, variant.getId(), 1);
        String orderCode = checkoutAndReturnCode(owner, "VNPAY");
        String txnRef = createVnpayTxnRef(owner, orderCode);

        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/" + txnRef)
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.txnRef").value(txnRef))
                .andExpect(jsonPath("$.data.orderCode").value(orderCode))
                .andExpect(jsonPath("$.data.amount").value(130_000))
                .andExpect(jsonPath("$.data.status").value("PENDING"));

        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/" + txnRef)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.txnRef").value(txnRef));

        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/" + txnRef)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.txnRef").value(txnRef));

        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/" + txnRef)
                        .header(HttpHeaders.AUTHORIZATION, bearer(stranger)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/VNP-MISSING-999")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminConfirmRefund_requiresAdminTransitionsRefundPendingAndRejectsInvalidStates() throws Exception {
        TestUser owner = createTestUser("vnpay.ref.owner", UserRole.CUSTOMER);
        TestUser sales = createTestUser("vnpay.ref.sales", UserRole.SALES);
        TestUser admin = createTestUser("vnpay.ref.admin", UserRole.ADMIN);

        Product product = createTestProduct("Mochi Refund Bowl", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Medium", 250_000L, 5);
        addCartItem(owner, variant.getId(), 1);
        String orderCode = checkoutAndReturnCode(owner, "VNPAY");
        String txnRef = createVnpayTxnRef(owner, orderCode);

        // Confirm via IPN then cancel order -> Payment becomes REFUND_PENDING
        Map<String, String> validSuccess = vnpayService.signParams(Map.of(
                "vnp_TxnRef", txnRef,
                "vnp_Amount", "28000000",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00"
        ));
        mockMvc.perform(withQueryParams(get(PAYMENTS_ENDPOINT + "/vnpay/ipn"), validSuccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("00"));

        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + orderCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        Payment refundPending = paymentRepository.findByTxnRef(txnRef).orElseThrow();
        assertThat(refundPending.getStatus()).isEqualTo(PaymentStatus.REFUND_PENDING);

        // SALES cannot confirm refund -> 403
        mockMvc.perform(post(ADMIN_PAYMENTS_ENDPOINT + "/" + refundPending.getId() + "/refund")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales)))
                .andExpect(status().isForbidden());

        // ADMIN transitions REFUND_PENDING -> REFUNDED + Order.paymentStatus = REFUNDED
        mockMvc.perform(post(ADMIN_PAYMENTS_ENDPOINT + "/" + refundPending.getId() + "/refund")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(refundPending.getId()))
                .andExpect(jsonPath("$.data.status").value("REFUNDED"));

        assertThat(paymentRepository.findById(refundPending.getId()).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.REFUNDED);
        assertThat(orderRepository.findByCode(orderCode).orElseThrow().getPaymentStatus())
                .isEqualTo(OrderPaymentStatus.REFUNDED);

        // Calling refund again on REFUNDED -> 409 CONFLICT
        mockMvc.perform(post(ADMIN_PAYMENTS_ENDPOINT + "/" + refundPending.getId() + "/refund")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isConflict());

        // Unknown payment id -> 404 NOT_FOUND
        mockMvc.perform(post(ADMIN_PAYMENTS_ENDPOINT + "/999999999/refund")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void concurrentIpnAndCustomerCancel_noDeadlockAndConsistentState() throws Exception {
        TestUser owner = createTestUser("vnpay.race", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Race Toy", ProductStatus.ACTIVE, null);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 5; round++) {
                ProductVariant variant = createVariant(product, "Round-" + round, 300_000L, 10);
                addCartItem(owner, variant.getId(), 2); // 600k -> free shipping, stock becomes 8
                String orderCode = checkoutAndReturnCode(owner, "VNPAY");
                String txnRef = createVnpayTxnRef(owner, orderCode);

                Map<String, String> validSuccess = vnpayService.signParams(Map.of(
                        "vnp_TmnCode", "TESTTMN1",
                        "vnp_TxnRef", txnRef,
                        "vnp_Amount", "60000000",
                        "vnp_ResponseCode", "00",
                        "vnp_TransactionStatus", "00",
                        "vnp_TransactionNo", "RACE-" + round
                ));

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);

                Future<VnpayIpnResponse> ipnFuture = pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return paymentService.handleIpn(validSuccess);
                });
                Future<OrderDetailResponse> cancelFuture = pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return orderService.cancelCustomerOrder(owner.user().getId(), orderCode);
                });

                assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
                start.countDown();

                VnpayIpnResponse ipnResponse = ipnFuture.get(15, TimeUnit.SECONDS);
                OrderDetailResponse cancelResponse = cancelFuture.get(15, TimeUnit.SECONDS);

                assertThat(cancelResponse.status()).isEqualTo(OrderStatus.CANCELLED);

                Order finalOrder = orderRepository.findByCode(orderCode).orElseThrow();
                Payment finalPayment = paymentRepository.findByTxnRef(txnRef).orElseThrow();

                assertThat(finalOrder.getStatus()).isEqualTo(OrderStatus.CANCELLED);
                assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty())
                        .isEqualTo(10);

                List<InventoryMovement> cancelMovements = inventoryMovementRepository
                        .findByVariantIdOrderByCreatedAtDescIdDesc(variant.getId()).stream()
                        .filter(m -> m.getReason() == InventoryMovementReason.CANCEL)
                        .toList();
                assertThat(cancelMovements).hasSize(1);
                assertThat(cancelMovements.get(0).getDelta()).isEqualTo(2);
                assertThat(cancelMovements.get(0).getRefId()).isEqualTo(finalOrder.getId());

                if ("00".equals(ipnResponse.rspCode())) {
                    // IPN settled CONFIRMED/PAID first, then cancel moved SUCCESS -> REFUND_PENDING
                    assertThat(finalOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
                    assertThat(finalPayment.getStatus()).isEqualTo(PaymentStatus.REFUND_PENDING);
                    assertThat(finalPayment.getPaidAt()).isNotNull();
                } else {
                    // Cancel settled PENDING_PAYMENT -> CANCELLED/FAILED first, then IPN saw non-PENDING -> 02
                    assertThat(ipnResponse.rspCode()).isEqualTo("02");
                    assertThat(finalOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.FAILED);
                    assertThat(finalPayment.getStatus()).isEqualTo(PaymentStatus.FAILED);
                    assertThat(finalPayment.getPaidAt()).isNull();
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private String createVnpayTxnRef(TestUser customer, String orderCode) throws Exception {
        MvcResult result = mockMvc.perform(post(PAYMENTS_ENDPOINT + "/vnpay/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", orderCode))))
                .andExpect(status().isCreated())
                .andReturn();
        return readData(result).path("txnRef").asText();
    }

    private MockHttpServletRequestBuilder withQueryParams(
            MockHttpServletRequestBuilder builder,
            Map<String, String> params
    ) {
        for (Map.Entry<String, String> entry : params.entrySet()) {
            builder.param(entry.getKey(), entry.getValue());
        }
        return builder;
    }

    private Map<String, String> parseQueryParams(String url) {
        String rawQuery = URI.create(url).getRawQuery();
        Map<String, String> result = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return result;
        }
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.US_ASCII);
                String value = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.US_ASCII);
                result.put(key, value);
            }
        }
        return result;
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

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private String bearer(TestUser testUser) {
        return "Bearer " + testUser.accessToken();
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
        String accessToken = jwtService.generateAccessToken(saved);
        return new TestUser(saved, accessToken);
    }

    private Product createTestProduct(String name, ProductStatus status, Instant deletedAt) {
        Category category = categoryRepository.findAllByOrderByIdAsc().stream()
                .findFirst()
                .orElseThrow();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Product product = new Product();
        product.setCategory(category);
        product.setName(name);
        product.setSlug("test-vnpay-" + suffix);
        product.setDescription("Test product for VNPay integration tests");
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
        variant.setSku("SKU-VNP-" + suffix);
        variant.setPrice(price);
        variant.setStockQty(stockQty);
        return productVariantRepository.saveAndFlush(variant);
    }

    private static String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private record TestUser(User user, String accessToken) {
    }
}
