package com.petcare.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.booking.domain.Booking;
import com.petcare.common.domain.BookingStatus;
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.repository.ServiceItemRepository;
import com.petcare.booking.repository.StaffShiftRepository;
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
import com.petcare.order.domain.OrderItem;
import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.PaymentMethod;
import com.petcare.order.repository.OrderItemRepository;
import com.petcare.order.repository.OrderRepository;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class AdminReportIntegrationTest extends AbstractIntegrationTest {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private ServiceItemRepository serviceItemRepository;

    @Autowired
    private StaffShiftRepository staffShiftRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdPaymentIds = new ArrayList<>();
    private final List<Long> createdOrderIds = new ArrayList<>();
    private final List<Long> createdBookingIds = new ArrayList<>();
    private final List<Long> createdPetIds = new ArrayList<>();
    private final List<Long> createdServiceIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();
    private final List<Long> createdCategoryIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        if (!createdPaymentIds.isEmpty()) {
            String placeholders = placeholders(createdPaymentIds.size());
            jdbcTemplate.update("DELETE FROM payments WHERE id IN (" + placeholders + ")", createdPaymentIds.toArray());
            createdPaymentIds.clear();
        }
        if (!createdOrderIds.isEmpty()) {
            String placeholders = placeholders(createdOrderIds.size());
            Object[] args = createdOrderIds.toArray();
            jdbcTemplate.update("DELETE FROM order_items WHERE order_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM orders WHERE id IN (" + placeholders + ")", args);
            createdOrderIds.clear();
        }
        if (!createdBookingIds.isEmpty()) {
            String placeholders = placeholders(createdBookingIds.size());
            jdbcTemplate.update("DELETE FROM bookings WHERE id IN (" + placeholders + ")", createdBookingIds.toArray());
            createdBookingIds.clear();
        }
        if (!createdPetIds.isEmpty()) {
            String placeholders = placeholders(createdPetIds.size());
            jdbcTemplate.update("DELETE FROM pets WHERE id IN (" + placeholders + ")", createdPetIds.toArray());
            createdPetIds.clear();
        }
        if (!createdServiceIds.isEmpty()) {
            String placeholders = placeholders(createdServiceIds.size());
            jdbcTemplate.update("DELETE FROM services WHERE id IN (" + placeholders + ")", createdServiceIds.toArray());
            createdServiceIds.clear();
        }
        if (!createdProductIds.isEmpty()) {
            String placeholders = placeholders(createdProductIds.size());
            Object[] args = createdProductIds.toArray();
            jdbcTemplate.update("DELETE FROM product_variants WHERE product_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM products WHERE id IN (" + placeholders + ")", args);
            createdProductIds.clear();
        }
        if (!createdCategoryIds.isEmpty()) {
            List<Long> reversed = new ArrayList<>(createdCategoryIds);
            Collections.reverse(reversed);
            for (Long categoryId : reversed) {
                jdbcTemplate.update("DELETE FROM categories WHERE id = ?", categoryId);
            }
            createdCategoryIds.clear();
        }
        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            Object[] args = createdUserIds.toArray();
            jdbcTemplate.update("DELETE FROM staff_shifts WHERE staff_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", args);
            createdUserIds.clear();
        }
    }

    @Test
    void dashboardSummaryCalculates100PercentNetRevenueAndExcludesPendingFailedRefunded() throws Exception {
        User admin = createUser("rpt.summary.admin", UserRole.ADMIN, UserStatus.ACTIVE);
        User activeCustomer = createUser("rpt.summary.cust1", UserRole.CUSTOMER, UserStatus.ACTIVE);
        createUser("rpt.summary.cust2", UserRole.CUSTOMER, UserStatus.LOCKED);
        User groomer = createUser("rpt.summary.groomer", UserRole.GROOMER, UserStatus.ACTIVE);
        String adminToken = jwtService.generateAccessToken(admin);

        long baselineCustomers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE role = 'CUSTOMER' AND status = 'ACTIVE'",
                Long.class
        );
        long baselineLowStock = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM product_variants pv JOIN products p ON p.id = pv.product_id "
                        + "WHERE p.deleted_at IS NULL AND pv.stock_qty <= 5",
                Long.class
        );

        String suffix = String.valueOf(System.nanoTime());
        Category category = createCategory("Report Cat " + suffix, "report-cat-" + suffix);
        Product activeProduct = createProduct(category, "Mochi Cake " + suffix, "mochi-cake-" + suffix, ProductStatus.ACTIVE, null);
        createVariant(activeProduct, "RPT-LOW-" + suffix, "Small", 90_000L, 2);
        createVariant(activeProduct, "RPT-OK-" + suffix, "Large", 180_000L, 20);

        Instant dec01MorningVn = LocalDate.of(2025, 12, 1).atTime(10, 0).atZone(VN_ZONE).toInstant();
        Instant dec02AfternoonVn = LocalDate.of(2025, 12, 2).atTime(15, 0).atZone(VN_ZONE).toInstant();

        // 1) COD COMPLETED order -> ORDER_FULL SUCCESS (420_000)
        Order codCompleted = createOrder(activeCustomer, "RPT-ORD-1-" + suffix, OrderStatus.COMPLETED, PaymentMethod.COD, OrderPaymentStatus.PAID, 420_000L, dec01MorningVn);
        createOrderPayment(codCompleted, PaymentType.ORDER_FULL, PaymentProvider.COD, PaymentStatus.SUCCESS, 420_000L, dec01MorningVn, dec01MorningVn);

        // 2) PayOS PENDING_PAYMENT order -> ORDER_FULL PENDING (500_000) - MUST BE EXCLUDED
        Order payosPending = createOrder(activeCustomer, "RPT-ORD-2-" + suffix, OrderStatus.PENDING_PAYMENT, PaymentMethod.PAYOS, OrderPaymentStatus.PENDING, 500_000L, dec01MorningVn);
        createOrderPayment(payosPending, PaymentType.ORDER_FULL, PaymentProvider.PAYOS, PaymentStatus.PENDING, 500_000L, null, dec01MorningVn);

        // 3) Cancelled order with FAILED payment -> MUST BE EXCLUDED
        Order payosFailed = createOrder(activeCustomer, "RPT-ORD-3-" + suffix, OrderStatus.CANCELLED, PaymentMethod.PAYOS, OrderPaymentStatus.FAILED, 300_000L, dec02AfternoonVn);
        createOrderPayment(payosFailed, PaymentType.ORDER_FULL, PaymentProvider.PAYOS, PaymentStatus.FAILED, 300_000L, null, dec02AfternoonVn);

        // 4) Spa booking COMPLETED -> BOOKING_DEPOSIT SUCCESS (90_000) + BOOKING_BALANCE SUCCESS (210_000)
        Pet pet = createPet(activeCustomer, "Bong " + suffix);
        ServiceItem service = createService("Spa Summary " + suffix);
        Booking completedBooking = createBooking(
                activeCustomer,
                pet,
                service,
                groomer,
                "RPT-BKG-1-" + suffix,
                BookingStatus.COMPLETED,
                300_000L,
                90_000L,
                dec01MorningVn,
                dec01MorningVn.plusSeconds(3600),
                dec01MorningVn
        );
        createBookingPayment(completedBooking, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, PaymentStatus.SUCCESS, 90_000L, dec01MorningVn, dec01MorningVn);
        createBookingPayment(completedBooking, PaymentType.BOOKING_BALANCE, PaymentProvider.CASH, PaymentStatus.SUCCESS, 210_000L, dec02AfternoonVn, dec02AfternoonVn);

        // 5) Cancelled booking with REFUNDED deposit (150_000) -> MUST BE EXCLUDED from totalRevenue & reported in refundedAmount
        Booking refundedBooking = createBooking(
                activeCustomer,
                pet,
                service,
                groomer,
                "RPT-BKG-2-" + suffix,
                BookingStatus.CANCELLED,
                500_000L,
                150_000L,
                dec02AfternoonVn,
                dec02AfternoonVn.plusSeconds(3600),
                dec02AfternoonVn
        );
        createBookingPayment(refundedBooking, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, PaymentStatus.REFUNDED, 150_000L, dec02AfternoonVn, dec02AfternoonVn);

        // 6) Cancelled booking with REFUND_PENDING deposit (120_000) -> MUST BE EXCLUDED from both totalRevenue and refundedAmount
        Booking refundPendingBooking = createBooking(
                activeCustomer,
                pet,
                service,
                groomer,
                "RPT-BKG-3-" + suffix,
                BookingStatus.CANCELLED,
                400_000L,
                120_000L,
                dec02AfternoonVn.plusSeconds(7200),
                dec02AfternoonVn.plusSeconds(10800),
                dec02AfternoonVn
        );
        createBookingPayment(refundPendingBooking, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, PaymentStatus.REFUND_PENDING, 120_000L, dec02AfternoonVn, dec02AfternoonVn);

        mockMvc.perform(get("/api/v1/admin/dashboard/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .param("from", "2025-12-01")
                        .param("to", "2025-12-05")
                        .param("lowStockThreshold", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.from").value("2025-12-01"))
                .andExpect(jsonPath("$.data.to").value("2025-12-05"))
                .andExpect(jsonPath("$.data.orderRevenue").value(420_000))
                .andExpect(jsonPath("$.data.bookingDepositRevenue").value(90_000))
                .andExpect(jsonPath("$.data.bookingBalanceRevenue").value(210_000))
                .andExpect(jsonPath("$.data.totalRevenue").value(720_000))
                .andExpect(jsonPath("$.data.refundedAmount").value(150_000))
                .andExpect(jsonPath("$.data.totalOrders").value(3))
                .andExpect(jsonPath("$.data.completedOrders").value(1))
                .andExpect(jsonPath("$.data.totalBookings").value(3))
                .andExpect(jsonPath("$.data.completedBookings").value(1))
                .andExpect(jsonPath("$.data.activeCustomers").value(baselineCustomers))
                .andExpect(jsonPath("$.data.lowStockCount").value(baselineLowStock + 1));
    }

    @Test
    void revenueReportGroupsInHoChiMinhTimezoneAndZeroFillsDaysAndMonths() throws Exception {
        User admin = createUser("rpt.rev.admin", UserRole.ADMIN, UserStatus.ACTIVE);
        User customer = createUser("rpt.rev.cust", UserRole.CUSTOMER, UserStatus.ACTIVE);
        User groomer = createUser("rpt.rev.groomer", UserRole.GROOMER, UserStatus.ACTIVE);
        String adminToken = jwtService.generateAccessToken(admin);

        String suffix = String.valueOf(System.nanoTime());
        // 2025-12-01T16:30:00Z == 2025-12-01 23:30:00 Asia/Ho_Chi_Minh -> 2025-12-01
        Instant dec01LateVn = Instant.parse("2025-12-01T16:30:00Z");
        // 2025-12-01T17:30:00Z == 2025-12-02 00:30:00 Asia/Ho_Chi_Minh -> 2025-12-02
        Instant dec02EarlyVn = Instant.parse("2025-12-01T17:30:00Z");

        Order order = createOrder(customer, "RPT-REV-ORD-" + suffix, OrderStatus.COMPLETED, PaymentMethod.COD, OrderPaymentStatus.PAID, 250_000L, dec01LateVn);
        createOrderPayment(order, PaymentType.ORDER_FULL, PaymentProvider.COD, PaymentStatus.SUCCESS, 250_000L, dec01LateVn, dec01LateVn);

        Pet pet = createPet(customer, "Bi " + suffix);
        ServiceItem service = createService("Spa Rev " + suffix);
        Booking booking = createBooking(
                customer,
                pet,
                service,
                groomer,
                "RPT-REV-BKG-" + suffix,
                BookingStatus.COMPLETED,
                300_000L,
                90_000L,
                dec02EarlyVn,
                dec02EarlyVn.plusSeconds(3600),
                dec02EarlyVn
        );
        createBookingPayment(booking, PaymentType.BOOKING_DEPOSIT, PaymentProvider.PAYOS, PaymentStatus.SUCCESS, 90_000L, dec02EarlyVn, dec02EarlyVn);
        createBookingPayment(booking, PaymentType.BOOKING_BALANCE, PaymentProvider.CASH, PaymentStatus.SUCCESS, 210_000L, dec02EarlyVn.plusSeconds(1200), dec02EarlyVn);

        // Daily time-series with zero-filled 2025-12-03
        mockMvc.perform(get("/api/v1/admin/reports/revenue")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .param("from", "2025-12-01")
                        .param("to", "2025-12-03")
                        .param("groupBy", "DAY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.groupBy").value("DAY"))
                .andExpect(jsonPath("$.data.totalRevenue").value(550_000))
                .andExpect(jsonPath("$.data.points.length()").value(3))
                .andExpect(jsonPath("$.data.points[0].period").value("2025-12-01"))
                .andExpect(jsonPath("$.data.points[0].totalRevenue").value(250_000))
                .andExpect(jsonPath("$.data.points[0].orderRevenue").value(250_000))
                .andExpect(jsonPath("$.data.points[0].transactionCount").value(1))
                .andExpect(jsonPath("$.data.points[1].period").value("2025-12-02"))
                .andExpect(jsonPath("$.data.points[1].totalRevenue").value(300_000))
                .andExpect(jsonPath("$.data.points[1].bookingDepositRevenue").value(90_000))
                .andExpect(jsonPath("$.data.points[1].bookingBalanceRevenue").value(210_000))
                .andExpect(jsonPath("$.data.points[1].transactionCount").value(2))
                .andExpect(jsonPath("$.data.points[2].period").value("2025-12-03"))
                .andExpect(jsonPath("$.data.points[2].totalRevenue").value(0))
                .andExpect(jsonPath("$.data.points[2].transactionCount").value(0));

        // Monthly time-series with zero-filled 2025-11 and 2026-01
        mockMvc.perform(get("/api/v1/admin/reports/revenue")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .param("from", "2025-11-15")
                        .param("to", "2026-01-10")
                        .param("groupBy", "MONTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groupBy").value("MONTH"))
                .andExpect(jsonPath("$.data.totalRevenue").value(550_000))
                .andExpect(jsonPath("$.data.points.length()").value(3))
                .andExpect(jsonPath("$.data.points[0].period").value("2025-11"))
                .andExpect(jsonPath("$.data.points[0].totalRevenue").value(0))
                .andExpect(jsonPath("$.data.points[1].period").value("2025-12"))
                .andExpect(jsonPath("$.data.points[1].totalRevenue").value(550_000))
                .andExpect(jsonPath("$.data.points[2].period").value("2026-01"))
                .andExpect(jsonPath("$.data.points[2].totalRevenue").value(0));
    }

    @Test
    void topProductsExcludesCancelledAndPendingPaymentOrders() throws Exception {
        User admin = createUser("rpt.top.admin", UserRole.ADMIN, UserStatus.ACTIVE);
        User customer = createUser("rpt.top.cust", UserRole.CUSTOMER, UserStatus.ACTIVE);
        String adminToken = jwtService.generateAccessToken(admin);

        String suffix = String.valueOf(System.nanoTime());
        Category category = createCategory("Top Cat " + suffix, "top-cat-" + suffix);
        Product product = createProduct(category, "Mochi Treat " + suffix, "mochi-treat-" + suffix, ProductStatus.ACTIVE, null);
        ProductVariant variantA = createVariant(product, "TOP-A-" + suffix, "Pack A", 100_000L, 50);
        ProductVariant variantB = createVariant(product, "TOP-B-" + suffix, "Pack B", 200_000L, 50);
        ProductVariant variantC = createVariant(product, "TOP-C-" + suffix, "Pack C", 50_000L, 50);

        Instant dec10Vn = LocalDate.of(2025, 12, 10).atTime(11, 0).atZone(VN_ZONE).toInstant();

        Order completed = createOrder(customer, "TOP-ORD-1-" + suffix, OrderStatus.COMPLETED, PaymentMethod.COD, OrderPaymentStatus.PAID, 500_000L, dec10Vn);
        createOrderItem(completed, variantA, product.getName(), variantA.getName(), variantA.getSku(), 100_000L, 3);
        createOrderItem(completed, variantB, product.getName(), variantB.getName(), variantB.getSku(), 200_000L, 1);

        Order confirmed = createOrder(customer, "TOP-ORD-2-" + suffix, OrderStatus.CONFIRMED, PaymentMethod.PAYOS, OrderPaymentStatus.PAID, 400_000L, dec10Vn.plusSeconds(600));
        createOrderItem(confirmed, variantB, product.getName(), variantB.getName(), variantB.getSku(), 200_000L, 2);

        Order cancelled = createOrder(customer, "TOP-ORD-3-" + suffix, OrderStatus.CANCELLED, PaymentMethod.COD, OrderPaymentStatus.FAILED, 500_000L, dec10Vn.plusSeconds(1200));
        createOrderItem(cancelled, variantC, product.getName(), variantC.getName(), variantC.getSku(), 50_000L, 10);

        Order pendingPayment = createOrder(customer, "TOP-ORD-4-" + suffix, OrderStatus.PENDING_PAYMENT, PaymentMethod.PAYOS, OrderPaymentStatus.PENDING, 400_000L, dec10Vn.plusSeconds(1800));
        createOrderItem(pendingPayment, variantC, product.getName(), variantC.getName(), variantC.getSku(), 50_000L, 8);

        // Both B and A have 3 unitsSold; B has higher grossRevenue (600_000 > 300_000); C is excluded.
        mockMvc.perform(get("/api/v1/admin/reports/top-products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .param("from", "2025-12-10")
                        .param("to", "2025-12-10")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].variantId").value(variantB.getId()))
                .andExpect(jsonPath("$.data[0].unitsSold").value(3))
                .andExpect(jsonPath("$.data[0].grossRevenue").value(600_000))
                .andExpect(jsonPath("$.data[1].variantId").value(variantA.getId()))
                .andExpect(jsonPath("$.data[1].unitsSold").value(3))
                .andExpect(jsonPath("$.data[1].grossRevenue").value(300_000));
    }

    @Test
    void bookingUtilizationComputesShiftAndBookedMinutesAndZeroWhenNoShifts() throws Exception {
        User admin = createUser("rpt.util.admin", UserRole.ADMIN, UserStatus.ACTIVE);
        User customer = createUser("rpt.util.cust", UserRole.CUSTOMER, UserStatus.ACTIVE);
        User groomerWithShift = createUser("rpt.util.groomer1", UserRole.GROOMER, UserStatus.ACTIVE, "Alice Groomer");
        User groomerNoShift = createUser("rpt.util.groomer2", UserRole.GROOMER, UserStatus.ACTIVE, "Zed Groomer");
        String adminToken = jwtService.generateAccessToken(admin);

        // 2025-12-01 is Monday (ISO dayOfWeek = 1)
        StaffShift mondayShift = new StaffShift();
        mondayShift.setStaffId(groomerWithShift.getId());
        mondayShift.setDayOfWeek((short) 1);
        mondayShift.setStartTime(LocalTime.of(9, 0));
        mondayShift.setEndTime(LocalTime.of(17, 0)); // 480 minutes
        staffShiftRepository.save(mondayShift);

        String suffix = String.valueOf(System.nanoTime());
        Pet pet = createPet(customer, "Luna " + suffix);
        ServiceItem service = createService("Spa Util " + suffix);

        Instant slot1Start = LocalDate.of(2025, 12, 1).atTime(10, 0).atZone(VN_ZONE).toInstant();
        Instant slot2Start = LocalDate.of(2025, 12, 1).atTime(13, 0).atZone(VN_ZONE).toInstant();
        Instant slot3Start = LocalDate.of(2025, 12, 1).atTime(15, 0).atZone(VN_ZONE).toInstant();

        createBooking(
                customer, pet, service, groomerWithShift,
                "UTIL-BKG-1-" + suffix, BookingStatus.COMPLETED,
                300_000L, 90_000L, slot1Start, slot1Start.plusSeconds(3600), slot1Start
        );
        createBooking(
                customer, pet, service, groomerWithShift,
                "UTIL-BKG-2-" + suffix, BookingStatus.CONFIRMED,
                300_000L, 90_000L, slot2Start, slot2Start.plusSeconds(5400), slot2Start
        );
        // CANCELLED booking must be ignored
        createBooking(
                customer, pet, service, groomerWithShift,
                "UTIL-BKG-3-" + suffix, BookingStatus.CANCELLED,
                300_000L, 90_000L, slot3Start, slot3Start.plusSeconds(3600), slot3Start
        );

        MvcResult result = mockMvc.perform(get("/api/v1/admin/reports/booking-utilization")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .param("from", "2025-12-01")
                        .param("to", "2025-12-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        JsonNode g1 = findGroomerNode(data, groomerWithShift.getId());
        JsonNode g2 = findGroomerNode(data, groomerNoShift.getId());

        assertThat(g1).isNotNull();
        assertThat(g1.path("bookedMinutes").asLong()).isEqualTo(150L);
        assertThat(g1.path("shiftMinutes").asLong()).isEqualTo(480L);
        assertThat(g1.path("bookingCount").asLong()).isEqualTo(2L);
        assertThat(g1.path("completedCount").asLong()).isEqualTo(1L);
        assertThat(g1.path("utilizationPercent").asDouble()).isEqualTo(31.3);

        assertThat(g2).isNotNull();
        assertThat(g2.path("bookedMinutes").asLong()).isEqualTo(0L);
        assertThat(g2.path("shiftMinutes").asLong()).isEqualTo(0L);
        assertThat(g2.path("bookingCount").asLong()).isEqualTo(0L);
        assertThat(g2.path("completedCount").asLong()).isEqualTo(0L);
        assertThat(g2.path("utilizationPercent").asDouble()).isEqualTo(0.0);
    }

    @Test
    void lowStockPaginationValidationAndRbacAreEnforced() throws Exception {
        User admin = createUser("rpt.rbac.admin", UserRole.ADMIN, UserStatus.ACTIVE);
        User sales = createUser("rpt.rbac.sales", UserRole.SALES, UserStatus.ACTIVE);
        User customer = createUser("rpt.rbac.cust", UserRole.CUSTOMER, UserStatus.ACTIVE);
        User groomer = createUser("rpt.rbac.groomer", UserRole.GROOMER, UserStatus.ACTIVE);

        String adminToken = jwtService.generateAccessToken(admin);
        String salesToken = jwtService.generateAccessToken(sales);
        String customerToken = jwtService.generateAccessToken(customer);
        String groomerToken = jwtService.generateAccessToken(groomer);

        String suffix = String.valueOf(System.nanoTime());
        Category category = createCategory("LowStock Cat " + suffix, "lowstock-cat-" + suffix);
        Product activeProduct = createProduct(category, "Stock Active " + suffix, "stock-active-" + suffix, ProductStatus.ACTIVE, null);
        Product deletedProduct = createProduct(category, "Stock Deleted " + suffix, "stock-deleted-" + suffix, ProductStatus.ACTIVE, Instant.now());

        ProductVariant zeroVariant = createVariant(activeProduct, "LS-0-" + suffix, "Zero", 50_000L, 0);
        ProductVariant oneVariant = createVariant(activeProduct, "LS-1-" + suffix, "One", 60_000L, 1);
        createVariant(activeProduct, "LS-6-" + suffix, "Six", 70_000L, 6);
        createVariant(deletedProduct, "LS-DEL-" + suffix, "Deleted", 40_000L, 0);

        // Low-stock threshold=1 returns only zeroVariant and oneVariant in ascending stockQty order
        mockMvc.perform(get("/api/v1/admin/reports/low-stock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .param("threshold", "1")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].variantId").value(zeroVariant.getId()))
                .andExpect(jsonPath("$.data[0].stockQty").value(0))
                .andExpect(jsonPath("$.meta.page").value(0))
                .andExpect(jsonPath("$.meta.size").value(1))
                .andExpect(jsonPath("$.meta.total").value(2));

        mockMvc.perform(get("/api/v1/admin/reports/low-stock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .param("threshold", "1")
                        .param("page", "1")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].variantId").value(oneVariant.getId()))
                .andExpect(jsonPath("$.data[0].stockQty").value(1));

        // from > to -> 400 VALIDATION_ERROR
        mockMvc.perform(get("/api/v1/admin/dashboard/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .param("from", "2025-12-10")
                        .param("to", "2025-12-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // SALES -> 403 on other 4 admin report endpoints
        for (String path : List.of(
                "/api/v1/admin/dashboard/summary",
                "/api/v1/admin/reports/revenue",
                "/api/v1/admin/reports/top-products",
                "/api/v1/admin/reports/booking-utilization"
        )) {
            mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken))
                    .andExpect(status().isForbidden());
        }

        // CUSTOMER and GROOMER -> 403 on all 5 endpoints
        for (String token : List.of(customerToken, groomerToken)) {
            for (String path : List.of(
                    "/api/v1/admin/dashboard/summary",
                    "/api/v1/admin/reports/revenue",
                    "/api/v1/admin/reports/top-products",
                    "/api/v1/admin/reports/booking-utilization",
                    "/api/v1/admin/reports/low-stock"
            )) {
                mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                        .andExpect(status().isForbidden());
            }
        }
    }

    private JsonNode findGroomerNode(JsonNode arrayNode, Long groomerId) {
        for (JsonNode item : arrayNode) {
            if (item.path("groomerId").asLong() == groomerId) {
                return item;
            }
        }
        return null;
    }

    private User createUser(String prefix, UserRole role, UserStatus status) {
        return createUser(prefix, role, status, "User " + prefix);
    }

    private User createUser(String prefix, UserRole role, UserStatus status, String fullName) {
        String email = prefix + "." + System.nanoTime() + "@mochipet.local";
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        user.setFullName(fullName);
        user.setRole(role);
        user.setStatus(status);
        User saved = userRepository.save(user);
        createdUserIds.add(saved.getId());
        return saved;
    }

    private Category createCategory(String name, String slug) {
        Category category = new Category();
        category.setName(name);
        category.setSlug(slug);
        Category saved = categoryRepository.save(category);
        createdCategoryIds.add(saved.getId());
        return saved;
    }

    private Product createProduct(Category category, String name, String slug, ProductStatus status, Instant deletedAt) {
        Product product = new Product();
        product.setCategory(category);
        product.setName(name);
        product.setSlug(slug);
        product.setTargetSpecies(TargetSpecies.DOG);
        product.setTargetAgeGroup(TargetAgeGroup.ALL);
        product.setStatus(status);
        product.setDeletedAt(deletedAt);
        Product saved = productRepository.save(product);
        createdProductIds.add(saved.getId());
        return saved;
    }

    private ProductVariant createVariant(Product product, String sku, String name, long price, int stockQty) {
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSku(sku);
        variant.setName(name);
        variant.setPrice(price);
        variant.setStockQty(stockQty);
        return productVariantRepository.save(variant);
    }

    private Order createOrder(
            User user,
            String code,
            OrderStatus status,
            PaymentMethod paymentMethod,
            OrderPaymentStatus paymentStatus,
            long total,
            Instant createdAt
    ) {
        Order order = new Order();
        order.setCode(code);
        order.setUserId(user.getId());
        order.setStatus(status);
        order.setSubtotal(total);
        order.setShippingFee(0L);
        order.setDiscount(0L);
        order.setTotal(total);
        order.setReceiverName("Mochi Tester");
        order.setReceiverPhone("0901234567");
        order.setShippingAddress("123 Nguyen Hue, Q1, TP.HCM");
        order.setPaymentMethod(paymentMethod);
        order.setPaymentStatus(paymentStatus);
        order.setCreatedAt(createdAt);
        order.setUpdatedAt(createdAt);
        Order saved = orderRepository.save(order);
        createdOrderIds.add(saved.getId());
        return saved;
    }

    private void createOrderItem(
            Order order,
            ProductVariant variant,
            String productName,
            String variantName,
            String sku,
            long unitPrice,
            int quantity
    ) {
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setVariant(variant);
        item.setProductName(productName);
        item.setVariantName(variantName);
        item.setSku(sku);
        item.setUnitPrice(unitPrice);
        item.setQuantity(quantity);
        orderItemRepository.save(item);
    }

    private Pet createPet(User owner, String name) {
        Pet pet = new Pet();
        pet.setOwner(owner);
        pet.setName(name);
        pet.setSpecies(PetSpecies.DOG);
        pet.setWeightKg(new BigDecimal("5.50"));
        Pet saved = petRepository.save(pet);
        createdPetIds.add(saved.getId());
        return saved;
    }

    private ServiceItem createService(String name) {
        ServiceItem service = new ServiceItem();
        service.setName(name);
        service.setType(ServiceType.SPA);
        service.setActive(true);
        ServiceItem saved = serviceItemRepository.save(service);
        createdServiceIds.add(saved.getId());
        return saved;
    }

    private Booking createBooking(
            User customer,
            Pet pet,
            ServiceItem service,
            User groomer,
            String code,
            BookingStatus status,
            long totalAmount,
            long depositAmount,
            Instant startTime,
            Instant endTime,
            Instant createdAt
    ) {
        Booking booking = new Booking();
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
        booking.setCode(code);
        booking.setStatus(status);
        booking.setTotalAmount(totalAmount);
        booking.setDepositAmount(depositAmount);
        booking.setStartTime(startTime);
        booking.setEndTime(endTime);
        booking.setHoldExpiresAt(createdAt.plusSeconds(900));
        booking.setCreatedAt(createdAt);
        booking.setUpdatedAt(createdAt);
        Booking saved = bookingRepository.save(booking);
        createdBookingIds.add(saved.getId());
        return saved;
    }

    private void createOrderPayment(
            Order order,
            PaymentType type,
            PaymentProvider provider,
            PaymentStatus status,
            long amount,
            Instant paidAt,
            Instant createdAt
    ) {
        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setOrderCode(order.getCode());
        payment.setUserId(order.getUserId());
        payment.setPaymentType(type);
        payment.setProvider(provider);
        payment.setTxnRef("TXN-" + System.nanoTime());
        payment.setAmount(amount);
        payment.setStatus(status);
        payment.setPaidAt(paidAt);
        payment.setCreatedAt(createdAt);
        Payment saved = paymentRepository.save(payment);
        createdPaymentIds.add(saved.getId());
    }

    private void createBookingPayment(
            Booking booking,
            PaymentType type,
            PaymentProvider provider,
            PaymentStatus status,
            long amount,
            Instant paidAt,
            Instant createdAt
    ) {
        Payment payment = new Payment();
        payment.setBookingId(booking.getId());
        payment.setBookingCode(booking.getCode());
        payment.setUserId(booking.getCustomerId());
        payment.setPaymentType(type);
        payment.setProvider(provider);
        payment.setTxnRef("TXN-" + System.nanoTime());
        payment.setAmount(amount);
        payment.setStatus(status);
        payment.setPaidAt(paidAt);
        payment.setCreatedAt(createdAt);
        Payment saved = paymentRepository.save(payment);
        createdPaymentIds.add(saved.getId());
    }

    private String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }
}
