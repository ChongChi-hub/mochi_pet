package com.petcare.payment.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.booking.domain.Booking;
import com.petcare.booking.domain.BookingStatus;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.notification.event.BookingNotificationEvent;
import com.petcare.notification.event.OrderNotificationEvent;
import com.petcare.notification.event.StaffScheduleEvent;
import com.petcare.order.domain.Order;
import com.petcare.order.domain.OrderPaymentStatus;
import com.petcare.order.domain.OrderStatus;
import com.petcare.order.domain.PaymentMethod;
import com.petcare.order.repository.OrderRepository;
import com.petcare.order.service.OrderService;
import com.petcare.payment.domain.Payment;
import com.petcare.payment.domain.PaymentProvider;
import com.petcare.payment.domain.PaymentStatus;
import com.petcare.payment.domain.PaymentType;
import com.petcare.payment.dto.BalancePaymentRequest;
import com.petcare.payment.dto.BalancePaymentResponse;
import com.petcare.payment.dto.PaymentResponse;
import com.petcare.payment.dto.VnpayCreateRequest;
import com.petcare.payment.dto.VnpayCreateResponse;
import com.petcare.payment.dto.VnpayIpnResponse;
import com.petcare.payment.dto.VnpayReturnResponse;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.user.domain.UserRole;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Payment orchestration for order and booking VNPay flows, counter balance settlement,
 * non-mutating return verification, idempotent IPN callbacks, lookup, and admin refund confirmation.
 */
@Service
public class PaymentService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final HexFormat UPPER_HEX = HexFormat.of().withUpperCase();
    private static final Set<BookingStatus> ALLOWED_BALANCE_BOOKING_STATUSES = EnumSet.of(
            BookingStatus.CONFIRMED,
            BookingStatus.CHECKED_IN,
            BookingStatus.IN_PROGRESS
    );

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final BookingRepository bookingRepository;
    private final OrderService orderService;
    private final VnpayService vnpayService;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            BookingRepository bookingRepository,
            OrderService orderService,
            VnpayService vnpayService,
            ObjectMapper objectMapper
    ) {
        this(
                paymentRepository,
                orderRepository,
                bookingRepository,
                orderService,
                vnpayService,
                objectMapper,
                Clock.systemUTC(),
                event -> {}
        );
    }

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            BookingRepository bookingRepository,
            OrderService orderService,
            VnpayService vnpayService,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this(
                paymentRepository,
                orderRepository,
                bookingRepository,
                orderService,
                vnpayService,
                objectMapper,
                clock,
                event -> {}
        );
    }

    @Autowired
    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            BookingRepository bookingRepository,
            OrderService orderService,
            VnpayService vnpayService,
            ObjectMapper objectMapper,
            ApplicationEventPublisher eventPublisher
    ) {
        this(
                paymentRepository,
                orderRepository,
                bookingRepository,
                orderService,
                vnpayService,
                objectMapper,
                Clock.systemUTC(),
                eventPublisher
        );
    }

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            BookingRepository bookingRepository,
            OrderService orderService,
            VnpayService vnpayService,
            ObjectMapper objectMapper,
            Clock clock,
            ApplicationEventPublisher eventPublisher
    ) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.bookingRepository = bookingRepository;
        this.orderService = orderService;
        this.vnpayService = vnpayService;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Creates a new PENDING VNPay payment transaction for either an unpaid order or a pending-deposit booking.
     */
    @Transactional
    public VnpayCreateResponse createVnpayPayment(Long userId, VnpayCreateRequest request, String clientIp) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }
        String orderCode = request != null ? InputValidationSupport.normalizeOptionalText(request.orderCode()) : null;
        String bookingCode = request != null ? InputValidationSupport.normalizeOptionalText(request.bookingCode()) : null;
        if ((orderCode == null) == (bookingCode == null)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Exactly one of orderCode or bookingCode is required");
        }

        if (orderCode != null) {
            return createOrderVnpayPayment(userId, orderCode, clientIp);
        }
        return createBookingDepositVnpayPayment(userId, bookingCode, clientIp);
    }

    /**
     * Verifies VNPay return URL query parameters for frontend display without mutating database state.
     */
    @Transactional(readOnly = true)
    public VnpayReturnResponse verifyReturn(Map<String, String> params) {
        Map<String, String> safeParams = params != null ? params : Map.of();
        boolean verified = vnpayService.verifySignature(safeParams);
        String txnRef = InputValidationSupport.normalizeOptionalText(safeParams.get("vnp_TxnRef"));
        String responseCode = InputValidationSupport.normalizeOptionalText(safeParams.get("vnp_ResponseCode"));
        String transactionStatus = InputValidationSupport.normalizeOptionalText(safeParams.get("vnp_TransactionStatus"));
        Long amount = parseVnpAmount(safeParams.get("vnp_Amount"));

        String orderCode = null;
        String bookingCode = null;
        if (txnRef != null) {
            Payment payment = paymentRepository.findByTxnRef(txnRef).orElse(null);
            if (payment != null) {
                if (payment.getOrder() != null) {
                    orderCode = payment.getOrder().getCode();
                }
                if (payment.getBooking() != null) {
                    bookingCode = payment.getBooking().getCode();
                }
            }
        }

        boolean success = verified
                && "00".equals(responseCode)
                && (transactionStatus == null || "00".equals(transactionStatus));

        String message;
        if (!verified) {
            message = "Invalid payment signature";
        } else if (success) {
            message = "Payment verified successfully";
        } else {
            message = "Payment failed or cancelled (code: " + (responseCode != null ? responseCode : "unknown") + ")";
        }

        return new VnpayReturnResponse(verified, success, orderCode, bookingCode, txnRef, amount, responseCode, message);
    }

    /**
     * Processes VNPay server-to-server IPN callbacks idempotently with canonical parent-then-payment locking.
     */
    @Transactional
    public VnpayIpnResponse handleIpn(Map<String, String> params) {
        Map<String, String> safeParams = params != null ? params : Map.of();
        if (!vnpayService.verifySignature(safeParams)) {
            return new VnpayIpnResponse("97", "Invalid Checksum");
        }

        String txnRef = InputValidationSupport.normalizeOptionalText(safeParams.get("vnp_TxnRef"));
        if (txnRef == null) {
            return new VnpayIpnResponse("01", "Order not Found");
        }

        // Resolve scalar parent ID before locking so canonical lock order (orders/bookings -> payments) prevents 40P01 deadlocks.
        Long orderId = paymentRepository.findOrderIdByTxnRef(txnRef).orElse(null);
        Long bookingId = orderId == null ? paymentRepository.findBookingIdByTxnRef(txnRef).orElse(null) : null;
        if (orderId == null && bookingId == null) {
            return new VnpayIpnResponse("01", "Order not Found");
        }

        Order order = orderId != null ? orderRepository.findByIdForUpdate(orderId).orElse(null) : null;
        Booking booking = bookingId != null ? bookingRepository.findByIdForUpdate(bookingId).orElse(null) : null;
        if (order == null && booking == null) {
            return new VnpayIpnResponse("01", "Order not Found");
        }

        Payment payment = paymentRepository.findByTxnRefForUpdate(txnRef).orElse(null);
        if (payment == null) {
            return new VnpayIpnResponse("01", "Order not Found");
        }

        Long amountFromVnp = parseVnpAmountExact(safeParams.get("vnp_Amount"));
        if (amountFromVnp == null || amountFromVnp != Math.multiplyExact(payment.getAmount(), 100L)) {
            return new VnpayIpnResponse("04", "Invalid Amount");
        }

        if (order != null) {
            return handleOrderIpn(order, payment, safeParams);
        }
        return handleBookingIpn(booking, payment, safeParams);
    }

    /**
     * Collects the remaining 70% booking balance either immediately via CASH or as a PENDING VNPay redirect URL.
     */
    @Transactional
    public BalancePaymentResponse recordBookingBalancePayment(
            String bookingCode,
            BalancePaymentRequest request,
            String clientIp
    ) {
        String normalizedCode = InputValidationSupport.normalizeOptionalText(bookingCode);
        if (normalizedCode == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Booking not found");
        }

        Booking booking = bookingRepository.findByCodeForUpdate(normalizedCode)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Booking not found"));

        if (!ALLOWED_BALANCE_BOOKING_STATUSES.contains(booking.getStatus())) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Booking balance cannot be collected in status: " + booking.getStatus()
            );
        }

        if (request == null || request.provider() == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Payment provider is required");
        }
        if (request.provider() == PaymentProvider.COD) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Only CASH or VNPAY is supported for booking balance");
        }

        long remaining = booking.getTotalAmount() - paymentRepository.sumSuccessfulAmountByBookingId(booking.getId());
        if (remaining <= 0) {
            throw new AppException(ErrorCode.CONFLICT, "Booking balance is already fully paid");
        }

        markPendingPaymentsFailed(
                paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId()),
                PaymentType.BOOKING_BALANCE
        );

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setPaymentType(PaymentType.BOOKING_BALANCE);
        payment.setProvider(request.provider());
        payment.setAmount(remaining);

        if (request.provider() == PaymentProvider.CASH) {
            String txnRef = generateTxnRef("CASH", booking.getCode());
            payment.setTxnRef(txnRef);
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(Instant.now(clock));
            Payment saved = paymentRepository.saveAndFlush(payment);
            publishBookingNotification(
                    booking,
                    "Đã thanh toán số dư tại quầy",
                    "Thanh toán tiền mặt số dư cho lịch hẹn " + booking.getCode() + " đã được ghi nhận."
            );
            publishStaffScheduleEvent(booking, "BALANCE_PAID");
            return new BalancePaymentResponse(PaymentResponse.from(saved), null);
        }

        String txnRef = generateTxnRef("VNP", booking.getCode());
        payment.setTxnRef(txnRef);
        payment.setStatus(PaymentStatus.PENDING);
        Payment saved = paymentRepository.saveAndFlush(payment);

        String paymentUrl = vnpayService.createPaymentUrlWithInfo(
                txnRef,
                remaining,
                "Thanh toan so du lich spa " + booking.getCode(),
                clientIp
        );
        return new BalancePaymentResponse(PaymentResponse.from(saved), paymentUrl);
    }

    /**
     * Retrieves a payment transaction by {@code txnRef} for the owning customer or admin/sales staff.
     */
    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long userId, UserRole role, String txnRef) {
        String normalizedTxnRef = InputValidationSupport.normalizeOptionalText(txnRef);
        if (normalizedTxnRef == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Payment not found");
        }

        Payment payment = paymentRepository.findByTxnRef(normalizedTxnRef)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Payment not found"));

        boolean isStaff = role == UserRole.ADMIN || role == UserRole.SALES;
        boolean isOrderOwner = userId != null
                && payment.getOrder() != null
                && payment.getOrder().getUser().getId().equals(userId);
        boolean isBookingCustomer = userId != null
                && payment.getBooking() != null
                && payment.getBooking().getCustomer().getId().equals(userId);
        if (!isStaff && !isOrderOwner && !isBookingCustomer) {
            throw new AppException(ErrorCode.FORBIDDEN, "Access denied");
        }

        return PaymentResponse.from(payment);
    }

    /**
     * Confirms a manual refund for a {@code REFUND_PENDING} order or booking payment.
     */
    @Transactional
    public PaymentResponse confirmRefund(Long paymentId) {
        if (paymentId == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Payment not found");
        }

        // Lock parent (Order or Booking) before Payment to enforce canonical lock order.
        Long orderId = paymentRepository.findOrderIdById(paymentId).orElse(null);
        Long bookingId = orderId == null ? paymentRepository.findBookingIdById(paymentId).orElse(null) : null;

        Order order = null;
        Booking booking = null;
        if (orderId != null) {
            order = orderRepository.findByIdForUpdate(orderId)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Order not found"));
        } else if (bookingId != null) {
            booking = bookingRepository.findByIdForUpdate(bookingId)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Booking not found"));
        }

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Payment not found"));

        if (payment.getStatus() != PaymentStatus.REFUND_PENDING) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Payment cannot be refunded from status: " + payment.getStatus()
            );
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        if (order != null) {
            order.setPaymentStatus(OrderPaymentStatus.REFUNDED);
            orderRepository.saveAndFlush(order);
        }

        Payment saved = paymentRepository.saveAndFlush(payment);
        if (order != null) {
            publishOrderNotification(
                    order,
                    "Hoàn tiền đơn hàng thành công",
                    "Khoản hoàn tiền cho đơn hàng " + order.getCode() + " đã được xác nhận."
            );
        } else if (booking != null) {
            publishBookingNotification(
                    booking,
                    "Hoàn tiền cọc lịch hẹn thành công",
                    "Khoản hoàn tiền cọc cho lịch hẹn " + booking.getCode() + " đã được xác nhận."
            );
        }
        return PaymentResponse.from(saved);
    }

    private VnpayCreateResponse createOrderVnpayPayment(Long userId, String orderCode, String clientIp) {
        Order order = orderRepository.findByCodeForUpdate(orderCode)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Order not found"));
        if (!order.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.NOT_FOUND, "Order not found");
        }

        if (order.getPaymentMethod() != PaymentMethod.VNPAY
                || order.getStatus() != OrderStatus.PENDING_PAYMENT
                || order.getPaymentStatus() != OrderPaymentStatus.PENDING) {
            throw new AppException(ErrorCode.CONFLICT, "Order is not eligible for VNPay payment");
        }
        if (order.getTotal() == null || order.getTotal() <= 0) {
            throw new AppException(ErrorCode.CONFLICT, "Order total must be positive");
        }

        markPendingPaymentsFailed(paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()), null);

        String txnRef = generateTxnRef("VNP", order.getCode());
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setPaymentType(PaymentType.ORDER_FULL);
        payment.setProvider(PaymentProvider.VNPAY);
        payment.setTxnRef(txnRef);
        payment.setAmount(order.getTotal());
        payment.setStatus(PaymentStatus.PENDING);
        paymentRepository.saveAndFlush(payment);

        String paymentUrl = vnpayService.createPaymentUrl(txnRef, order.getTotal(), order.getCode(), clientIp);
        return new VnpayCreateResponse(paymentUrl, txnRef, order.getTotal(), order.getCode(), null);
    }

    private VnpayCreateResponse createBookingDepositVnpayPayment(Long userId, String bookingCode, String clientIp) {
        Booking booking = bookingRepository.findByCodeForUpdate(bookingCode)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Booking not found"));
        if (!booking.getCustomer().getId().equals(userId)) {
            throw new AppException(ErrorCode.NOT_FOUND, "Booking not found");
        }

        Instant now = Instant.now(clock);
        if (booking.getStatus() != BookingStatus.PENDING_DEPOSIT
                || booking.getHoldExpiresAt() == null
                || booking.getHoldExpiresAt().isBefore(now)) {
            throw new AppException(ErrorCode.CONFLICT, "Booking is not eligible for deposit payment");
        }
        if (booking.getDepositAmount() == null || booking.getDepositAmount() <= 0) {
            throw new AppException(ErrorCode.CONFLICT, "Booking deposit amount must be positive");
        }

        markPendingPaymentsFailed(
                paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId()),
                PaymentType.BOOKING_DEPOSIT
        );

        String txnRef = generateTxnRef("VNP", booking.getCode());
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setPaymentType(PaymentType.BOOKING_DEPOSIT);
        payment.setProvider(PaymentProvider.VNPAY);
        payment.setTxnRef(txnRef);
        payment.setAmount(booking.getDepositAmount());
        payment.setStatus(PaymentStatus.PENDING);
        paymentRepository.saveAndFlush(payment);

        String paymentUrl = vnpayService.createPaymentUrlWithInfo(
                txnRef,
                booking.getDepositAmount(),
                "Thanh toan coc lich spa " + booking.getCode(),
                clientIp
        );
        return new VnpayCreateResponse(paymentUrl, txnRef, booking.getDepositAmount(), null, booking.getCode());
    }

    private VnpayIpnResponse handleOrderIpn(Order order, Payment payment, Map<String, String> safeParams) {
        if (payment.getStatus() != PaymentStatus.PENDING || order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return new VnpayIpnResponse("02", "Order already confirmed");
        }

        payment.setRawResponse(serializeParams(safeParams));

        String responseCode = InputValidationSupport.normalizeOptionalText(safeParams.get("vnp_ResponseCode"));
        String transactionStatus = InputValidationSupport.normalizeOptionalText(safeParams.get("vnp_TransactionStatus"));

        if ("00".equals(responseCode) && "00".equals(transactionStatus)) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(Instant.now(clock));
            order.setStatus(OrderStatus.CONFIRMED);
            order.setPaymentStatus(OrderPaymentStatus.PAID);
            paymentRepository.saveAndFlush(payment);
            orderRepository.saveAndFlush(order);
            publishOrderNotification(
                    order,
                    "Thanh toán đơn hàng thành công",
                    "Đơn hàng " + order.getCode() + " đã thanh toán VNPay thành công và được xác nhận."
            );
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            order.setStatus(OrderStatus.CANCELLED);
            order.setPaymentStatus(OrderPaymentStatus.FAILED);
            // Flush both entities before restoreStockForOrder invokes clearAutomatically=true bulk stock update.
            paymentRepository.saveAndFlush(payment);
            orderRepository.saveAndFlush(order);

            String note = "Hủy/thất bại thanh toán VNPay (" + (responseCode != null ? responseCode : "unknown") + ")";
            orderService.restoreStockForOrder(order, order.getUser(), note);
            publishOrderNotification(
                    order,
                    "Thanh toán đơn hàng thất bại",
                    "Thanh toán VNPay cho đơn hàng " + order.getCode() + " không thành công. Đơn hàng đã được hủy."
            );
        }

        return new VnpayIpnResponse("00", "Confirm Success");
    }

    private VnpayIpnResponse handleBookingIpn(Booking booking, Payment payment, Map<String, String> safeParams) {
        if (payment.getStatus() != PaymentStatus.PENDING) {
            return new VnpayIpnResponse("02", "Order already confirmed");
        }

        payment.setRawResponse(serializeParams(safeParams));

        String responseCode = InputValidationSupport.normalizeOptionalText(safeParams.get("vnp_ResponseCode"));
        String transactionStatus = InputValidationSupport.normalizeOptionalText(safeParams.get("vnp_TransactionStatus"));
        boolean gatewaySuccess = "00".equals(responseCode) && "00".equals(transactionStatus);

        if (payment.getPaymentType() == PaymentType.BOOKING_DEPOSIT) {
            if (booking.getStatus() != BookingStatus.PENDING_DEPOSIT) {
                // Never resurrect an EXPIRED or CANCELLED booking on a late deposit IPN.
                payment.setStatus(PaymentStatus.FAILED);
                paymentRepository.saveAndFlush(payment);
                return new VnpayIpnResponse("02", "Order already confirmed");
            }
            if (gatewaySuccess) {
                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setPaidAt(Instant.now(clock));
                booking.setStatus(BookingStatus.CONFIRMED);
            } else {
                // Leave booking in PENDING_DEPOSIT so customer can retry before holdExpiresAt.
                payment.setStatus(PaymentStatus.FAILED);
            }
        } else if (payment.getPaymentType() == PaymentType.BOOKING_BALANCE) {
            if (!ALLOWED_BALANCE_BOOKING_STATUSES.contains(booking.getStatus())) {
                payment.setStatus(PaymentStatus.FAILED);
                paymentRepository.saveAndFlush(payment);
                return new VnpayIpnResponse("02", "Order already confirmed");
            }
            if (gatewaySuccess) {
                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setPaidAt(Instant.now(clock));
            } else {
                payment.setStatus(PaymentStatus.FAILED);
            }
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.saveAndFlush(payment);
            return new VnpayIpnResponse("02", "Order already confirmed");
        }

        paymentRepository.saveAndFlush(payment);
        bookingRepository.saveAndFlush(booking);
        if (payment.getPaymentType() == PaymentType.BOOKING_DEPOSIT && gatewaySuccess) {
            publishBookingNotification(
                    booking,
                    "Đặt cọc lịch hẹn thành công",
                    "Lịch hẹn " + booking.getCode() + " đã được xác nhận sau khi thanh toán tiền cọc."
            );
            publishStaffScheduleEvent(booking, "DEPOSIT_PAID");
        } else if (payment.getPaymentType() == PaymentType.BOOKING_BALANCE && gatewaySuccess) {
            publishBookingNotification(
                    booking,
                    "Thanh toán phần còn lại thành công",
                    "Số dư lịch hẹn " + booking.getCode() + " đã được thanh toán thành công qua VNPay."
            );
            publishStaffScheduleEvent(booking, "BALANCE_PAID");
        }
        return new VnpayIpnResponse("00", "Confirm Success");
    }

    private void publishOrderNotification(Order order, String title, String content) {
        eventPublisher.publishEvent(new OrderNotificationEvent(
                order.getUser().getId(),
                title,
                content,
                "/orders/" + order.getCode()
        ));
    }

    private void publishBookingNotification(Booking booking, String title, String content) {
        eventPublisher.publishEvent(new BookingNotificationEvent(
                booking.getCustomer().getId(),
                title,
                content,
                "/bookings/" + booking.getCode()
        ));
    }

    private void publishStaffScheduleEvent(Booking booking, String action) {
        Long groomerId = booking.getGroomer() != null ? booking.getGroomer().getId() : null;
        eventPublisher.publishEvent(new StaffScheduleEvent(
                booking.getCode(),
                groomerId,
                booking.getStatus(),
                action,
                Instant.now(clock)
        ));
    }

    private void markPendingPaymentsFailed(List<Payment> existing, PaymentType typeFilter) {
        List<Payment> toUpdate = new ArrayList<>();
        for (Payment payment : existing) {
            if (payment.getStatus() == PaymentStatus.PENDING
                    && (typeFilter == null || payment.getPaymentType() == typeFilter)) {
                payment.setStatus(PaymentStatus.FAILED);
                toUpdate.add(payment);
            }
        }
        if (!toUpdate.isEmpty()) {
            paymentRepository.saveAllAndFlush(toUpdate);
        }
    }

    private String serializeParams(Map<String, String> params) {
        try {
            return objectMapper.writeValueAsString(new TreeMap<>(params));
        } catch (JsonProcessingException ex) {
            throw new AppException(ErrorCode.INTERNAL_ERROR, "Failed to serialize VNPay payload");
        }
    }

    private static Long parseVnpAmount(String rawAmount) {
        Long exact = parseVnpAmountExact(rawAmount);
        return exact != null ? exact / 100L : null;
    }

    private static Long parseVnpAmountExact(String rawAmount) {
        String normalized = InputValidationSupport.normalizeOptionalText(rawAmount);
        if (normalized == null) {
            return null;
        }
        try {
            long value = Long.parseLong(normalized);
            return value > 0 ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String generateTxnRef(String prefix, String code) {
        byte[] randomBytes = new byte[4];
        SECURE_RANDOM.nextBytes(randomBytes);
        String candidate = prefix + "-" + code.toUpperCase(Locale.ROOT) + "-" + UPPER_HEX.formatHex(randomBytes);
        return candidate.length() <= 64 ? candidate : candidate.substring(0, 64);
    }
}
