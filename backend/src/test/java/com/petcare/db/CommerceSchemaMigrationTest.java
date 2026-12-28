package com.petcare.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.exception.ErrorCode;
import com.petcare.order.domain.Cart;
import com.petcare.order.domain.CartItem;
import com.petcare.order.domain.Order;
import com.petcare.order.domain.OrderItem;
import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.PaymentMethod;
import com.petcare.order.repository.CartItemRepository;
import com.petcare.order.repository.CartRepository;
import com.petcare.order.repository.OrderItemRepository;
import com.petcare.order.repository.OrderRepository;
import com.petcare.payment.config.PayosProperties;
import com.petcare.payment.domain.Payment;
import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

class CommerceSchemaMigrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PayosProperties payosProperties;

    @Test
    void v7AndV12MigrationsCreateCommerceTablesConstraintsAndPayosChecks() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("1", "2", "3", "4", "5", "6", "7", "12");

        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN ('carts', 'cart_items', 'orders', 'order_items', 'payments')
                """,
                String.class
        );
        assertThat(tables).containsExactlyInAnyOrder(
                "carts",
                "cart_items",
                "orders",
                "order_items",
                "payments"
        );

        List<String> indexes = jdbcTemplate.queryForList(
                """
                SELECT indexname FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname IN (
                      'idx_orders_user_created',
                      'idx_orders_status_created',
                      'idx_order_items_order_id',
                      'idx_payments_order_id',
                      'idx_product_variants_product_id',
                      'idx_product_images_product_sort',
                      'idx_products_brand_active'
                  )
                """,
                String.class
        );
        assertThat(indexes).containsExactlyInAnyOrder(
                "idx_orders_user_created",
                "idx_orders_status_created",
                "idx_order_items_order_id",
                "idx_payments_order_id",
                "idx_product_variants_product_id",
                "idx_product_images_product_sort",
                "idx_products_brand_active"
        );
    }

    @Test
    void v7SchemaConstraintsRejectInvalidAmountsQuantitiesEnumsAndXorLinks() {
        Long userId = jdbcTemplate.queryForObject("SELECT id FROM users ORDER BY id LIMIT 1", Long.class);
        Long variantId = jdbcTemplate.queryForObject("SELECT id FROM product_variants ORDER BY id LIMIT 1", Long.class);

        jdbcTemplate.update("INSERT INTO carts (user_id) VALUES (?) ON CONFLICT (user_id) DO NOTHING", userId);
        Long cartId = jdbcTemplate.queryForObject("SELECT id FROM carts WHERE user_id = ?", Long.class, userId);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO cart_items (cart_id, variant_id, quantity) VALUES (?, ?, 0)",
                cartId, variantId
        )).isInstanceOf(DataIntegrityViolationException.class);

        jdbcTemplate.update(
                "INSERT INTO cart_items (cart_id, variant_id, quantity) VALUES (?, ?, 1)",
                cartId, variantId
        );
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO cart_items (cart_id, variant_id, quantity) VALUES (?, ?, 2)",
                cartId, variantId
        )).isInstanceOf(DataIntegrityViolationException.class);
        jdbcTemplate.update("DELETE FROM cart_items WHERE cart_id = ? AND variant_id = ?", cartId, variantId);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO orders (
                    code, user_id, status, subtotal, shipping_fee, discount, total,
                    receiver_name, receiver_phone, shipping_address, payment_method, payment_status
                ) VALUES (
                    'ORD-BAD-STATUS', ?, 'UNKNOWN', 100000, 0, 0, 100000,
                    'Test', '0900000000', '123 Le Loi', 'COD', 'PENDING'
                )
                """,
                userId
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO orders (
                    code, user_id, status, subtotal, shipping_fee, discount, total,
                    receiver_name, receiver_phone, shipping_address, payment_method, payment_status
                ) VALUES (
                    'ORD-BAD-METHOD', ?, 'CONFIRMED', 100000, 0, 0, 100000,
                    'Test', '0900000000', '123 Le Loi', 'MOMO', 'PENDING'
                )
                """,
                userId
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO orders (
                    code, user_id, status, subtotal, shipping_fee, discount, total,
                    receiver_name, receiver_phone, shipping_address, payment_method, payment_status
                ) VALUES (
                    'ORD-BAD-METHOD-VNPAY', ?, 'CONFIRMED', 100000, 0, 0, 100000,
                    'Test', '0900000000', '123 Le Loi', 'VNPAY', 'PENDING'
                )
                """,
                userId
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO payments (payment_type, provider, txn_ref, amount, status)
                VALUES ('ORDER_FULL', 'PAYOS', 'TXN-NO-LINK', 100000, 'PENDING')
                """
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO payments (booking_id, payment_type, provider, txn_ref, amount, status)
                VALUES (1, 'BOOKING_DEPOSIT', 'VNPAY', 'TXN-BAD-PROVIDER', 100000, 'PENDING')
                """
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO payments (booking_id, payment_type, provider, txn_ref, amount, status)
                VALUES (1, 'BOOKING_DEPOSIT', 'PAYOS', 'TXN-BAD-AMOUNT', 0, 'PENDING')
                """
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional
    void commerceEntitiesAndRepositoriesPersistAndQueryCleanly() {
        User customer = new User();
        customer.setEmail("commerce.customer@petcare.local");
        customer.setPasswordHash(passwordEncoder.encode("Password123!"));
        customer.setFullName("Khach Hang Thu Nghiem");
        customer.setRole(UserRole.CUSTOMER);
        customer.setStatus(UserStatus.ACTIVE);
        customer = userRepository.saveAndFlush(customer);

        ProductVariant variant = productVariantRepository.findAll().getFirst();

        Cart cart = new Cart();
        cart.setUserId(customer.getId());
        cart = cartRepository.saveAndFlush(cart);

        CartItem cartItem = new CartItem();
        cartItem.setCart(cart);
        cartItem.setVariant(variant);
        cartItem.setQuantity(2);
        cartItem = cartItemRepository.saveAndFlush(cartItem);

        Order order = new Order();
        order.setCode("MP-20261219-TEST01");
        order.setUserId(customer.getId());
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setSubtotal(200_000L);
        order.setShippingFee(30_000L);
        order.setDiscount(0L);
        order.setTotal(230_000L);
        order.setReceiverName("Nguyen Van A");
        order.setReceiverPhone("0901234567");
        order.setShippingAddress("12 Nguyen Hue, Q1, TP.HCM");
        order.setPaymentMethod(PaymentMethod.PAYOS);
        order.setPaymentStatus(OrderPaymentStatus.PENDING);
        order.setNote("Giao gio hanh chinh");
        order = orderRepository.saveAndFlush(order);

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(order);
        orderItem.setVariant(variant);
        orderItem.setProductName(variant.getProduct().getName());
        orderItem.setVariantName(variant.getName());
        orderItem.setSku(variant.getSku());
        orderItem.setUnitPrice(100_000L);
        orderItem.setQuantity(2);
        orderItem = orderItemRepository.saveAndFlush(orderItem);

        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setOrderCode(order.getCode());
        payment.setUserId(customer.getId());
        payment.setPaymentType(PaymentType.ORDER_FULL);
        payment.setProvider(PaymentProvider.PAYOS);
        payment.setTxnRef("1734768000001");
        payment.setAmount(230_000L);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setRawResponse("{\"code\":\"00\"}");
        payment.setPaidAt(Instant.now());
        payment = paymentRepository.saveAndFlush(payment);

        entityManager.clear();

        assertThat(cartRepository.findByUserId(customer.getId())).isPresent();
        assertThat(cartItemRepository.findByCartIdOrderByIdAsc(cart.getId())).hasSize(1);
        assertThat(cartItemRepository.findByCartIdAndVariantId(cart.getId(), variant.getId())).isPresent();
        assertThat(cartItemRepository.findByIdAndCartUserId(cartItem.getId(), customer.getId())).isPresent();
        assertThat(orderRepository.findByCodeAndUserId("MP-20261219-TEST01", customer.getId())).isPresent();
        assertThat(orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())).hasSize(1);

        Payment reloadedPayment = paymentRepository.findByTxnRefForUpdate("1734768000001").orElseThrow();
        assertThat(reloadedPayment.getRawResponse()).contains("\"00\"");
        assertThat(reloadedPayment.getOrderId()).isEqualTo(order.getId());
    }

    @Test
    @Transactional
    void productVariantAtomicStockUpdateRespectsAvailableStock() {
        ProductVariant variant = productVariantRepository.findAll().stream()
                .filter(v -> v.getStockQty() >= 5)
                .findFirst()
                .orElseThrow();
        Long variantId = variant.getId();
        int initialStock = variant.getStockQty();
        int initialVersion = variant.getVersion();

        int decremented = productVariantRepository.decrementStockIfAvailable(variantId, initialStock - 1);
        assertThat(decremented).isEqualTo(1);

        ProductVariant afterDecrement = productVariantRepository.findById(variantId).orElseThrow();
        assertThat(afterDecrement.getStockQty()).isEqualTo(1);
        assertThat(afterDecrement.getVersion()).isEqualTo(initialVersion + 1);

        int insufficient = productVariantRepository.decrementStockIfAvailable(variantId, 2);
        assertThat(insufficient).isZero();

        ProductVariant unchanged = productVariantRepository.findById(variantId).orElseThrow();
        assertThat(unchanged.getStockQty()).isEqualTo(1);
        assertThat(unchanged.getVersion()).isEqualTo(initialVersion + 1);

        int incremented = productVariantRepository.incrementStock(variantId, 3);
        assertThat(incremented).isEqualTo(1);

        ProductVariant afterIncrement = productVariantRepository.findById(variantId).orElseThrow();
        assertThat(afterIncrement.getStockQty()).isEqualTo(4);
        assertThat(afterIncrement.getVersion()).isEqualTo(initialVersion + 2);
    }

    @Test
    void payosPropertiesAndOutOfStockErrorCodeAreConfigured() {
        assertThat(ErrorCode.OUT_OF_STOCK.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(ErrorCode.OUT_OF_STOCK.getCode()).isEqualTo("OUT_OF_STOCK");
        assertThat(payosProperties.getClientId()).isNotBlank();
        assertThat(payosProperties.getApiKey()).isNotBlank();
        assertThat(payosProperties.getChecksumKey()).isNotBlank();
        assertThat(payosProperties.getBaseUrl()).isEqualTo("https://api-merchant.payos.vn");
        assertThat(payosProperties.getReturnUrl()).contains("payos-return");
        assertThat(payosProperties.getCancelUrl()).contains("payos-return");
    }

    @Test
    @Transactional
    void v15MigrationSupportsShipperRoleReadyForShippingStatusColumnsAndIndexes() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("15");

        List<String> orderColumns = jdbcTemplate.queryForList(
                """
                SELECT column_name FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'orders'
                  AND column_name IN ('shipper_id', 'shipper_assigned_at', 'delivered_at')
                """,
                String.class
        );
        assertThat(orderColumns).containsExactlyInAnyOrder(
                "shipper_id",
                "shipper_assigned_at",
                "delivered_at"
        );

        List<String> indexes = jdbcTemplate.queryForList(
                """
                SELECT indexname FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname IN ('idx_orders_ready_for_shipping', 'idx_orders_shipper_status_created')
                """,
                String.class
        );
        assertThat(indexes).containsExactlyInAnyOrder(
                "idx_orders_ready_for_shipping",
                "idx_orders_shipper_status_created"
        );

        User customer = new User();
        customer.setEmail("v15.customer@petcare.local");
        customer.setPasswordHash(passwordEncoder.encode("Password123!"));
        customer.setFullName("V15 Customer");
        customer.setRole(UserRole.CUSTOMER);
        customer.setStatus(UserStatus.ACTIVE);
        customer = userRepository.saveAndFlush(customer);

        User shipper = new User();
        shipper.setEmail("v15.shipper@petcare.local");
        shipper.setPasswordHash(passwordEncoder.encode("Password123!"));
        shipper.setFullName("V15 Shipper");
        shipper.setRole(UserRole.SHIPPER);
        shipper.setStatus(UserStatus.ACTIVE);
        shipper = userRepository.saveAndFlush(shipper);

        Order order = new Order();
        order.setCode("MP-V15-SHIP-01");
        order.setUserId(customer.getId());
        order.setStatus(OrderStatus.READY_FOR_SHIPPING);
        order.setSubtotal(100_000L);
        order.setShippingFee(30_000L);
        order.setDiscount(0L);
        order.setTotal(130_000L);
        order.setReceiverName("Nguoi Nhan");
        order.setReceiverPhone("0901234567");
        order.setShippingAddress("123 Le Loi");
        order.setPaymentMethod(PaymentMethod.COD);
        order.setPaymentStatus(OrderPaymentStatus.PENDING);
        order.setShipperId(shipper.getId());
        order.setShipperName(shipper.getFullName());
        order.setShipperPhone(shipper.getPhone());
        order.setShipperAssignedAt(Instant.now());
        order = orderRepository.saveAndFlush(order);

        entityManager.clear();

        Order reloaded = orderRepository.findByCode("MP-V15-SHIP-01").orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(OrderStatus.READY_FOR_SHIPPING);
        assertThat(reloaded.getShipperId()).isEqualTo(shipper.getId());
        assertThat(reloaded.getShipperAssignedAt()).isNotNull();
    }

    @Test
    void v16MigrationSupportsDeliveryFailedStatusColumnsAndAttemptCountConstraint() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("16");

        List<String> orderColumns = jdbcTemplate.queryForList(
                """
                SELECT column_name FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'orders'
                  AND column_name IN ('delivery_failure_reason', 'delivery_failed_at', 'delivery_attempt_count')
                """,
                String.class
        );
        assertThat(orderColumns).containsExactlyInAnyOrder(
                "delivery_failure_reason",
                "delivery_failed_at",
                "delivery_attempt_count"
        );

        Long userId = jdbcTemplate.queryForObject("SELECT id FROM users ORDER BY id LIMIT 1", Long.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO orders (
                    code, user_id, status, subtotal, shipping_fee, discount, total,
                    receiver_name, receiver_phone, shipping_address, payment_method, payment_status,
                    delivery_attempt_count
                ) VALUES (
                    'ORD-BAD-ATTEMPT', ?, 'DELIVERY_FAILED', 100000, 0, 0, 100000,
                    'Test', '0900000000', '123 Le Loi', 'COD', 'PENDING', -1
                )
                """,
                userId
        )).isInstanceOf(DataIntegrityViolationException.class);

        jdbcTemplate.update(
                """
                INSERT INTO orders (
                    code, user_id, status, subtotal, shipping_fee, discount, total,
                    receiver_name, receiver_phone, shipping_address, payment_method, payment_status,
                    delivery_failure_reason, delivery_failed_at, delivery_attempt_count
                ) VALUES (
                    'ORD-V16-OK', ?, 'DELIVERY_FAILED', 100000, 0, 0, 100000,
                    'Test', '0900000000', '123 Le Loi', 'COD', 'PENDING',
                    'Khach khong nghe may', NOW(), 1
                )
                """,
                userId
        );
        try {
            Order reloaded = orderRepository.findByCode("ORD-V16-OK").orElseThrow();
            assertThat(reloaded.getStatus()).isEqualTo(OrderStatus.DELIVERY_FAILED);
            assertThat(reloaded.getDeliveryFailureReason()).isEqualTo("Khach khong nghe may");
            assertThat(reloaded.getDeliveryFailedAt()).isNotNull();
            assertThat(reloaded.getDeliveryAttemptCount()).isEqualTo(1);
        } finally {
            jdbcTemplate.update("DELETE FROM orders WHERE code = 'ORD-V16-OK'");
        }
    }
}
