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
import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.OrderStatus;
import com.petcare.order.dto.OrderDetailResponse;
import com.petcare.order.repository.OrderRepository;
import com.petcare.order.service.OrderService;
import com.petcare.payment.config.PayosProperties;
import com.petcare.payment.domain.Payment;
import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.payment.dto.PayosPaymentInfo;
import com.petcare.payment.dto.PayosPaymentLinkResult;
import com.petcare.payment.dto.PayosWebhookRequest;
import com.petcare.payment.dto.PayosWebhookResponse;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.payment.service.PaymentService;
import com.petcare.payment.service.PayosService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
class PayosIntegrationTest extends AbstractIntegrationTest {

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
    private PayosProperties payosProperties;

    @MockitoSpyBean
    private PayosService payosService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();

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
    void createPayosPayment_createsPendingPaymentWithQrLinkAndEnforcesAuthorizationAndState() throws Exception {
        TestUser owner = createTestUser("payos.owner", UserRole.CUSTOMER);
        TestUser otherCustomer = createTestUser("payos.other", UserRole.CUSTOMER);
        TestUser sales = createTestUser("payos.sales", UserRole.SALES);

        Product product = createTestProduct("Mochi PayOS Kibble", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "1.5kg", 200_000L, 10);

        addCartItem(owner, variant.getId(), 1); // 200k + 30k shipping = 230k
        String payosOrderCode = checkoutAndReturnCode(owner, "PAYOS");

        MvcResult createResult = mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", payosOrderCode))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.checkoutUrl").isNotEmpty())
                .andExpect(jsonPath("$.data.qrCode").isNotEmpty())
                .andExpect(jsonPath("$.data.paymentLinkId").isNotEmpty())
                .andExpect(jsonPath("$.data.txnRef").isNotEmpty())
                .andExpect(jsonPath("$.data.payosOrderCode").isNumber())
                .andExpect(jsonPath("$.data.amount").value(230_000))
                .andExpect(jsonPath("$.data.orderCode").value(payosOrderCode))
                .andReturn();

        JsonNode data = readData(createResult);
        String firstTxnRef = data.path("txnRef").asText();
        long numericCode = data.path("payosOrderCode").asLong();
        assertThat(firstTxnRef).isEqualTo(String.valueOf(numericCode));
        assertThat(numericCode).isPositive();
        assertThat(data.path("checkoutUrl").asText()).isEqualTo("https://pay.payos.vn/web/pl-" + numericCode);

        Payment firstPayment = paymentRepository.findByTxnRef(firstTxnRef).orElseThrow();
        assertThat(firstPayment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(firstPayment.getPaymentType()).isEqualTo(PaymentType.ORDER_FULL);
        assertThat(firstPayment.getProvider()).isEqualTo(PaymentProvider.PAYOS);
        assertThat(firstPayment.getAmount()).isEqualTo(230_000L);

        // Retrying create marks previous PENDING payment FAILED and creates a fresh PENDING one
        MvcResult retryResult = mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", payosOrderCode))))
                .andExpect(status().isCreated())
                .andReturn();
        String secondTxnRef = readData(retryResult).path("txnRef").asText();
        assertThat(secondTxnRef).isNotEqualTo(firstTxnRef);
        assertThat(paymentRepository.findByTxnRef(firstTxnRef).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.FAILED);
        assertThat(paymentRepository.findByTxnRef(secondTxnRef).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.PENDING);

        // Foreign customer -> 404
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherCustomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", payosOrderCode))))
                .andExpect(status().isNotFound());

        // Non-CUSTOMER role -> 403
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", payosOrderCode))))
                .andExpect(status().isForbidden());

        // COD order -> 409 CONFLICT
        addCartItem(owner, variant.getId(), 1);
        String codOrderCode = checkoutAndReturnCode(owner, "COD");
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", codOrderCode))))
                .andExpect(status().isConflict());

        // Cancelled (non-PENDING_PAYMENT) PayOS order -> 409 CONFLICT
        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + payosOrderCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isOk());
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", payosOrderCode))))
                .andExpect(status().isConflict());
    }

    @Test
    void payosReturn_isPublicVerifiesViaPayosApiAndSyncsAuthoritativeTerminalStates() throws Exception {
        TestUser owner = createTestUser("payos.ret", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Return Toy", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Standard", 150_000L, 6);

        // Unknown orderCode -> verified=false, status=NOT_FOUND
        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/payos/return")
                        .param("orderCode", "999999999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verified").value(false))
                .andExpect(jsonPath("$.data.success").value(false))
                .andExpect(jsonPath("$.data.status").value("NOT_FOUND"));

        addCartItem(owner, variant.getId(), 1); // 150k + 30k = 180k, stock becomes 5
        String orderCode = checkoutAndReturnCode(owner, "PAYOS");
        long payosOrderCode = createPayosOrderCode(owner, orderCode);

        // 1. Gateway still PENDING even when cancel=true -> non-mutating
        doReturn(new PayosPaymentInfo(payosOrderCode, "pl-" + payosOrderCode, 180_000L, 0L, 180_000L, "PENDING"))
                .when(payosService).getPaymentLinkInfo(payosOrderCode);

        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/payos/return")
                        .param("orderCode", String.valueOf(payosOrderCode))
                        .param("cancel", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.success").value(false))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.orderCode").value(orderCode))
                .andExpect(jsonPath("$.data.txnRef").value(String.valueOf(payosOrderCode)))
                .andExpect(jsonPath("$.data.amount").value(180_000));

        assertThat(orderRepository.findByCode(orderCode).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(paymentRepository.findByTxnRef(String.valueOf(payosOrderCode)).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.PENDING);

        // 2. Gateway returns PAID -> settles order CONFIRMED/PAID and payment SUCCESS
        doReturn(new PayosPaymentInfo(payosOrderCode, "pl-" + payosOrderCode, 180_000L, 180_000L, 0L, "PAID"))
                .when(payosService).getPaymentLinkInfo(payosOrderCode);

        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/payos/return")
                        .param("orderCode", String.valueOf(payosOrderCode)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.success").value(true))
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.orderCode").value(orderCode))
                .andExpect(jsonPath("$.data.amount").value(180_000));

        Order confirmedOrder = orderRepository.findByCode(orderCode).orElseThrow();
        Payment paidPayment = paymentRepository.findByTxnRef(String.valueOf(payosOrderCode)).orElseThrow();
        assertThat(confirmedOrder.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(confirmedOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
        assertThat(paidPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(paidPayment.getPaidAt()).isNotNull();

        // 3. Second order where PayOS reports CANCELLED -> settles CANCELLED/FAILED and restores stock
        addCartItem(owner, variant.getId(), 1); // stock becomes 4
        String cancelledOrderCode = checkoutAndReturnCode(owner, "PAYOS");
        long cancelledPayosCode = createPayosOrderCode(owner, cancelledOrderCode);

        doReturn(new PayosPaymentInfo(cancelledPayosCode, "pl-" + cancelledPayosCode, 180_000L, 0L, 180_000L, "CANCELLED"))
                .when(payosService).getPaymentLinkInfo(cancelledPayosCode);

        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/payos/return")
                        .param("orderCode", String.valueOf(cancelledPayosCode))
                        .param("cancel", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.success").value(false))
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        Order cancelledOrder = orderRepository.findByCode(cancelledOrderCode).orElseThrow();
        Payment failedPayment = paymentRepository.findByTxnRef(String.valueOf(cancelledPayosCode)).orElseThrow();
        assertThat(cancelledOrder.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelledOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.FAILED);
        assertThat(failedPayment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(5);
    }

    @Test
    void payosWebhook_validatesRealHmacSignatureAmountAndIsIdempotentOnSuccess() throws Exception {
        TestUser owner = createTestUser("payos.wh.ok", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Webhook Treats", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Pack", 550_000L, 8);

        addCartItem(owner, variant.getId(), 1); // 550k >= 500k -> shipping = 0, total = 550k
        String orderCode = checkoutAndReturnCode(owner, "PAYOS");
        long payosOrderCode = createPayosOrderCode(owner, orderCode);
        String txnRef = String.valueOf(payosOrderCode);

        // 1. Invalid HMAC signature -> 400 VALIDATION_ERROR
        PayosWebhookRequest badSignature = new PayosWebhookRequest(
                "00",
                "success",
                true,
                webhookData(payosOrderCode, 550_000L, "00", "FT-BAD"),
                "0000deadbeef"
        );
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badSignature)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // 2. Unknown orderCode with valid HMAC -> 200 OK {success: false}
        PayosWebhookRequest unknownOrder = signedWebhook("00", "success", true,
                webhookData(888888888888L, 550_000L, "00", "FT-MISSING"));
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unknownOrder)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false));

        // 3. Amount mismatch with valid HMAC -> 400 VALIDATION_ERROR
        PayosWebhookRequest wrongAmount = signedWebhook("00", "success", true,
                webhookData(payosOrderCode, 100_000L, "00", "FT-MISMATCH"));
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wrongAmount)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // 4. Valid success webhook -> 200 OK {success: true} + CONFIRMED + PAID + SUCCESS + rawResponse
        PayosWebhookRequest validSuccess = signedWebhook("00", "success", true,
                webhookData(payosOrderCode, 550_000L, "00", "FT-14599999"));
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validSuccess)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Webhook processed"));

        Order confirmedOrder = orderRepository.findByCode(orderCode).orElseThrow();
        Payment succeededPayment = paymentRepository.findByTxnRef(txnRef).orElseThrow();
        assertThat(confirmedOrder.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(confirmedOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
        assertThat(succeededPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(succeededPayment.getPaidAt()).isNotNull();
        assertThat(succeededPayment.getRawResponse()).contains("FT-14599999");

        Instant firstPaidAt = succeededPayment.getPaidAt();

        // 5. Replayed/duplicate webhook -> 200 OK {success: true, message: "Order already confirmed"} and no second mutation
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validSuccess)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Order already confirmed"));

        assertThat(paymentRepository.findByTxnRef(txnRef).orElseThrow().getPaidAt()).isEqualTo(firstPaidAt);
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(7);
    }

    @Test
    void payosWebhook_failedPaymentCancelsOrderRestoresStockAndRecordsCancelMovement() throws Exception {
        TestUser owner = createTestUser("payos.wh.fail", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Failed Bed", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Large", 300_000L, 5);

        addCartItem(owner, variant.getId(), 2); // 600k -> free shipping, stock becomes 3
        String orderCode = checkoutAndReturnCode(owner, "PAYOS");
        long payosOrderCode = createPayosOrderCode(owner, orderCode);
        String txnRef = String.valueOf(payosOrderCode);

        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(3);

        PayosWebhookRequest failedWebhook = signedWebhook("01", "cancelled", false,
                webhookData(payosOrderCode, 600_000L, "24", "FT-FAIL-24"));

        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(failedWebhook)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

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

        // Replaying failed webhook must be idempotent without double-restoring stock
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(failedWebhook)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order already confirmed"));
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQty()).isEqualTo(5);
    }

    @Test
    void getPayment_allowsOwnerAdminSalesAndRejectsOtherCustomer() throws Exception {
        TestUser owner = createTestUser("payos.get.owner", UserRole.CUSTOMER);
        TestUser stranger = createTestUser("payos.get.stranger", UserRole.CUSTOMER);
        TestUser sales = createTestUser("payos.get.sales", UserRole.SALES);
        TestUser admin = createTestUser("payos.get.admin", UserRole.ADMIN);

        Product product = createTestProduct("Mochi Collar", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Small", 100_000L, 4);
        addCartItem(owner, variant.getId(), 1);
        String orderCode = checkoutAndReturnCode(owner, "PAYOS");
        String txnRef = String.valueOf(createPayosOrderCode(owner, orderCode));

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

        mockMvc.perform(get(PAYMENTS_ENDPOINT + "/999999999999")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminConfirmRefund_requiresAdminTransitionsRefundPendingAndRejectsInvalidStates() throws Exception {
        TestUser owner = createTestUser("payos.ref.owner", UserRole.CUSTOMER);
        TestUser sales = createTestUser("payos.ref.sales", UserRole.SALES);
        TestUser admin = createTestUser("payos.ref.admin", UserRole.ADMIN);

        Product product = createTestProduct("Mochi Refund Bowl", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Medium", 250_000L, 5);
        addCartItem(owner, variant.getId(), 1);
        String orderCode = checkoutAndReturnCode(owner, "PAYOS");
        long payosOrderCode = createPayosOrderCode(owner, orderCode);
        String txnRef = String.valueOf(payosOrderCode);

        PayosWebhookRequest validSuccess = signedWebhook("00", "success", true,
                webhookData(payosOrderCode, 280_000L, "00", "FT-REFUND"));
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validSuccess)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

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
                .andExpect(jsonPath("$.data.status").value("REFUNDED"))
                .andExpect(jsonPath("$.data.refundedAt").isNotEmpty());

        Payment refunded = paymentRepository.findById(refundPending.getId()).orElseThrow();
        assertThat(refunded.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(refunded.getRefundedAt()).isNotNull();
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
    void concurrentWebhookAndCustomerCancel_noDeadlockAndConsistentState() throws Exception {
        TestUser owner = createTestUser("payos.race", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Race Toy", ProductStatus.ACTIVE, null);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 5; round++) {
                ProductVariant variant = createVariant(product, "Round-" + round, 300_000L, 10);
                addCartItem(owner, variant.getId(), 2); // 600k -> free shipping, stock becomes 8
                String orderCode = checkoutAndReturnCode(owner, "PAYOS");
                long payosOrderCode = createPayosOrderCode(owner, orderCode);
                String txnRef = String.valueOf(payosOrderCode);

                PayosWebhookRequest validSuccess = signedWebhook("00", "success", true,
                        webhookData(payosOrderCode, 600_000L, "00", "RACE-" + round));

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);

                Future<PayosWebhookResponse> webhookFuture = pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return paymentService.handlePayosWebhook(validSuccess);
                });
                Future<OrderDetailResponse> cancelFuture = pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return orderService.cancelCustomerOrder(owner.user().getId(), orderCode);
                });

                assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
                start.countDown();

                PayosWebhookResponse webhookResponse = webhookFuture.get(15, TimeUnit.SECONDS);
                OrderDetailResponse cancelResponse = cancelFuture.get(15, TimeUnit.SECONDS);

                assertThat(cancelResponse.status()).isEqualTo(OrderStatus.CANCELLED);
                assertThat(webhookResponse.success()).isTrue();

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

                if ("Webhook processed".equals(webhookResponse.message())) {
                    assertThat(finalOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
                    assertThat(finalPayment.getStatus()).isEqualTo(PaymentStatus.REFUND_PENDING);
                    assertThat(finalPayment.getPaidAt()).isNotNull();
                } else {
                    assertThat(webhookResponse.message()).isEqualTo("Order already confirmed");
                    assertThat(finalOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.FAILED);
                    assertThat(finalPayment.getStatus()).isEqualTo(PaymentStatus.FAILED);
                    assertThat(finalPayment.getPaidAt()).isNull();
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void paidOrderCancelWithRefundBankInfoAndUpdateRefundBankInfoLifecycle() throws Exception {
        TestUser owner = createTestUser("payos.rb.owner", UserRole.CUSTOMER);
        TestUser stranger = createTestUser("payos.rb.stranger", UserRole.CUSTOMER);
        TestUser admin = createTestUser("payos.rb.admin", UserRole.ADMIN);

        Product product = createTestProduct("Mochi Refund Bank Toy", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Standard", 500_000L, 5);
        addCartItem(owner, variant.getId(), 1);
        String orderCode = checkoutAndReturnCode(owner, "PAYOS");
        long payosOrderCode = createPayosOrderCode(owner, orderCode);
        String txnRef = String.valueOf(payosOrderCode);

        PayosWebhookRequest validSuccess = signedWebhook("00", "success", true,
                webhookData(payosOrderCode, 500_000L, "00", "FT-REFBANK-1"));
        mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validSuccess)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // 1. Customer cancels PAID order with RefundBankInfoRequest -> normalized and stored on Payment & returned in OrderDetailResponse
        mockMvc.perform(post(ORDERS_ENDPOINT + "/" + orderCode + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bankCode", "vcb",
                                "bankName", " Vietcombank ",
                                "accountNumber", "0123456789",
                                "accountName", " nguyen van a "
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.latestPaymentStatus").value("REFUND_PENDING"))
                .andExpect(jsonPath("$.data.latestRefundBankInfo.bankCode").value("VCB"))
                .andExpect(jsonPath("$.data.latestRefundBankInfo.bankName").value("Vietcombank"))
                .andExpect(jsonPath("$.data.latestRefundBankInfo.accountNumber").value("0123456789"))
                .andExpect(jsonPath("$.data.latestRefundBankInfo.accountName").value("NGUYEN VAN A"))
                .andExpect(jsonPath("$.data.latestRefundBankInfo.submittedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.latestPaymentRefundedAt").isEmpty());

        Payment payment = paymentRepository.findByTxnRef(txnRef).orElseThrow();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUND_PENDING);
        assertThat(payment.getRefundBankCode()).isEqualTo("VCB");
        assertThat(payment.getRefundBankName()).isEqualTo("Vietcombank");
        assertThat(payment.getRefundAccountNumber()).isEqualTo("0123456789");
        assertThat(payment.getRefundAccountName()).isEqualTo("NGUYEN VAN A");
        assertThat(payment.getRefundSubmittedAt()).isNotNull();

        // 1b. Admin receives persistent notification alerting the refund request with deep link
        mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].type").value("ORDER"))
                .andExpect(jsonPath("$.data[0].title").value("Yêu cầu hoàn tiền đơn hàng"))
                .andExpect(jsonPath("$.data[0].link").value("/admin/orders?code=" + orderCode))
                .andExpect(jsonPath("$.data[0].read").value(false));

        // 2. Non-owner gets 403 FORBIDDEN on PUT /api/v1/payments/{id}/refund-bank-info
        mockMvc.perform(put(PAYMENTS_ENDPOINT + "/" + payment.getId() + "/refund-bank-info")
                        .header(HttpHeaders.AUTHORIZATION, bearer(stranger))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bankCode", "970436",
                                "bankName", "Vietcombank",
                                "accountNumber", "9988776655",
                                "accountName", "STRANGER"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // 3. Invalid account number gets 400 VALIDATION_ERROR with Vietnamese validation message
        mockMvc.perform(put(PAYMENTS_ENDPOINT + "/" + payment.getId() + "/refund-bank-info")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bankCode", "970436",
                                "bankName", "Vietcombank",
                                "accountNumber", "12-3",
                                "accountName", "NGUYEN VAN A"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details[0]")
                        .value("accountNumber: Số tài khoản hoàn tiền phải từ 4 đến 32 ký tự chữ hoặc số"));

        // 4. Owner updates refund bank info while REFUND_PENDING -> 200 OK
        mockMvc.perform(put(PAYMENTS_ENDPOINT + "/" + payment.getId() + "/refund-bank-info")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bankCode", "970415",
                                "bankName", "VietinBank",
                                "accountNumber", "101234567890",
                                "accountName", "tran thi b"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(payment.getId()))
                .andExpect(jsonPath("$.data.refundBankInfo.bankCode").value("970415"))
                .andExpect(jsonPath("$.data.refundBankInfo.bankName").value("VietinBank"))
                .andExpect(jsonPath("$.data.refundBankInfo.accountNumber").value("101234567890"))
                .andExpect(jsonPath("$.data.refundBankInfo.accountName").value("TRAN THI B"))
                .andExpect(jsonPath("$.data.refundBankInfo.submittedAt").isNotEmpty());

        // 4b. Admin receives notification that customer updated refund bank details
        mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("Khách đã gửi STK hoàn tiền đơn hàng"))
                .andExpect(jsonPath("$.data[0].link").value("/admin/orders?code=" + orderCode));

        // 5. Admin confirms refund -> REFUNDED + refundedAt set, visible in OrderDetailResponse
        mockMvc.perform(post(ADMIN_PAYMENTS_ENDPOINT + "/" + payment.getId() + "/refund")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REFUNDED"))
                .andExpect(jsonPath("$.data.refundedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.refundBankInfo.accountNumber").value("101234567890"));

        mockMvc.perform(get(ORDERS_ENDPOINT + "/" + orderCode)
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.latestPaymentStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.data.latestPaymentRefundedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.latestRefundBankInfo.accountNumber").value("101234567890"));

        // 6. Updating refund bank info on non-REFUND_PENDING payment -> 409 CONFLICT
        mockMvc.perform(put(PAYMENTS_ENDPOINT + "/" + payment.getId() + "/refund-bank-info")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bankCode", "970415",
                                "bankName", "VietinBank",
                                "accountNumber", "109999999999",
                                "accountName", "TRAN THI B"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));
    }

    private long createPayosOrderCode(TestUser customer, String orderCode) throws Exception {
        MvcResult result = mockMvc.perform(post(PAYMENTS_ENDPOINT + "/payos/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderCode", orderCode))))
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
        data.put("counterAccountBankId", null);
        data.put("counterAccountBankName", "null");
        data.put("counterAccountName", "undefined");
        return data;
    }

    private PayosWebhookRequest signedWebhook(String code, String desc, boolean success, Map<String, Object> data)
            throws Exception {
        TreeMap<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            Object val = entry.getValue();
            String normalized;
            if (val == null) {
                normalized = "";
            } else {
                String text = String.valueOf(val);
                normalized = ("null".equals(text) || "undefined".equals(text)) ? "" : text;
            }
            sorted.put(entry.getKey(), normalized);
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
        product.setSlug("test-payos-" + suffix);
        product.setDescription("Test product for PayOS integration tests");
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
        variant.setSku("SKU-POS-" + suffix);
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
