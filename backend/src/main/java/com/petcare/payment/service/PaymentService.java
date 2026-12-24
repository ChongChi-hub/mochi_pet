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
import com.petcare.order.domain.OrderChannel;
import com.petcare.order.domain.OrderPaymentStatus;
import com.petcare.order.domain.OrderStatus;
import com.petcare.order.domain.PaymentMethod;
import com.petcare.order.dto.PosCheckoutResponse;
import com.petcare.order.repository.OrderRepository;
import com.petcare.order.service.OrderService;
import com.petcare.payment.domain.Payment;
import com.petcare.payment.domain.PaymentProvider;
import com.petcare.payment.domain.PaymentStatus;
import com.petcare.payment.domain.PaymentType;
import com.petcare.payment.dto.BalancePaymentRequest;
import com.petcare.payment.dto.BalancePaymentResponse;
import com.petcare.payment.dto.PaymentResponse;
import com.petcare.payment.dto.PayosCreateRequest;
import com.petcare.payment.dto.PayosCreateResponse;
import com.petcare.payment.dto.PayosPaymentInfo;
import com.petcare.payment.dto.PayosPaymentLinkResult;
import com.petcare.payment.dto.PayosReturnResponse;
import com.petcare.payment.dto.PayosWebhookRequest;
import com.petcare.payment.dto.PayosWebhookResponse;
import com.petcare.payment.dto.RefundBankInfoRequest;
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
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Payment orchestration for order and booking PayOS VietQR flows, counter balance settlement,
 * server-verified return synchronization, idempotent webhook handling, lookup, and admin refund confirmation.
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
    private final PayosService payosService;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate writeTxTemplate;
    private final TransactionTemplate readOnlyTxTemplate;

    @Autowired
    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            BookingRepository bookingRepository,
            OrderService orderService,
            PayosService payosService,
            ObjectMapper objectMapper,
            ApplicationEventPublisher eventPublisher,
            PlatformTransactionManager transactionManager
    ) {
        this(
                paymentRepository,
                orderRepository,
                bookingRepository,
                orderService,
                payosService,
                objectMapper,
                Clock.systemUTC(),
                eventPublisher,
                transactionManager
        );
    }

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            BookingRepository bookingRepository,
            OrderService orderService,
            PayosService payosService,
            ObjectMapper objectMapper,
            Clock clock,
            ApplicationEventPublisher eventPublisher,
            PlatformTransactionManager transactionManager
    ) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.bookingRepository = bookingRepository;
        this.orderService = orderService;
        this.payosService = payosService;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
        if (transactionManager != null) {
            this.writeTxTemplate = new TransactionTemplate(transactionManager);
            this.readOnlyTxTemplate = new TransactionTemplate(transactionManager);
            this.readOnlyTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
            this.readOnlyTxTemplate.setReadOnly(true);
        } else {
            this.writeTxTemplate = null;
            this.readOnlyTxTemplate = null;
        }
    }

    /**
     * Creates a PayOS VietQR payment request for a PENDING_PAYMENT POS counter order,
     * gracefully falling back to manual bank-transfer confirmation if the PayOS gateway is unavailable.
     */
    @Transactional
    public PosCheckoutResponse createPosPayosPayment(String orderCode) {
        Order order = orderRepository.findByCodeForUpdate(orderCode)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));
        if (order.getOrderChannel() != OrderChannel.POS
                || order.getPaymentMethod() != PaymentMethod.PAYOS
                || order.getStatus() != OrderStatus.PENDING_PAYMENT
                || order.getPaymentStatus() != OrderPaymentStatus.PENDING) {
            throw new AppException(ErrorCode.CONFLICT, "Đơn hàng tại quầy không ở trạng thái chờ chuyển khoản");
        }

        markPendingPaymentsFailed(paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()), null);

        long payosOrderCode = generatePayosOrderCode();
        String txnRef = String.valueOf(payosOrderCode);
        String paymentUrl = null;
        String qrCode = null;
        boolean payosLinkAvailable = false;

        try {
            PayosPaymentLinkResult link = payosService.createPaymentLink(
                    payosOrderCode,
                    order.getTotal(),
                    "MochiPet " + order.getCode()
            );
            paymentUrl = link.checkoutUrl();
            qrCode = link.qrCode();
            payosLinkAvailable = paymentUrl != null && !paymentUrl.isBlank();
        } catch (AppException ex) {
            // Allow counter staff to accept direct bank transfer even if PayOS sandbox/credentials are offline.
            txnRef = "POS-CK-" + payosOrderCode;
        }

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setPaymentType(PaymentType.ORDER_FULL);
        payment.setProvider(PaymentProvider.PAYOS);
        payment.setTxnRef(txnRef);
        payment.setAmount(order.getTotal());
        payment.setStatus(PaymentStatus.PENDING);
        paymentRepository.saveAndFlush(payment);

        return new PosCheckoutResponse(
                orderService.getAdminOrder(order.getCode()),
                paymentUrl,
                qrCode,
                txnRef,
                payosLinkAvailable
        );
    }

    /**
     * Creates a new PENDING PayOS payment link for either an unpaid order or a pending-deposit booking.
     */
    @Transactional
    public PayosCreateResponse createPayosPayment(Long userId, PayosCreateRequest request) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục");
        }
        String orderCode = request != null ? InputValidationSupport.normalizeOptionalText(request.orderCode()) : null;
        String bookingCode = request != null ? InputValidationSupport.normalizeOptionalText(request.bookingCode()) : null;
        if ((orderCode == null) == (bookingCode == null)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vui lòng cung cấp đúng một mã đơn hàng hoặc mã lịch hẹn");
        }

        if (orderCode != null) {
            return createOrderPayosPayment(userId, orderCode);
        }
        return createBookingDepositPayosPayment(userId, bookingCode);
    }

    /**
     * Verifies return query {@code orderCode} directly against PayOS API and synchronizes terminal state idempotently.
     */
    public PayosReturnResponse verifyAndSyncReturn(Long orderCode, Boolean cancel) {
        if (orderCode == null || orderCode <= 0) {
            return new PayosReturnResponse(false, false, "NOT_FOUND", null, null, null, null, "Không tìm thấy giao dịch thanh toán");
        }

        String txnRef = String.valueOf(orderCode);
        PaymentReturnContext context = readPaymentReturnContext(txnRef);
        if (context == null) {
            return new PayosReturnResponse(
                    false,
                    false,
                    "NOT_FOUND",
                    null,
                    null,
                    txnRef,
                    null,
                    "Không tìm thấy giao dịch thanh toán"
            );
        }

        PayosPaymentInfo info;
        try {
            info = payosService.getPaymentLinkInfo(orderCode);
        } catch (AppException ex) {
            if (ex.getErrorCode() == ErrorCode.NOT_FOUND) {
                return new PayosReturnResponse(
                        false,
                        false,
                        "NOT_FOUND",
                        context.orderCode(),
                        context.bookingCode(),
                        txnRef,
                        context.amount(),
                        "Không tìm thấy liên kết thanh toán PayOS"
                );
            }
            throw ex;
        }

        String rawStatus = InputValidationSupport.normalizeOptionalText(info.status());
        String normalizedStatus = rawStatus != null ? rawStatus.toUpperCase(Locale.ROOT) : "PENDING";

        if ("PAID".equals(normalizedStatus) && info.amountPaid() >= context.amount()) {
            String rawJson = serializeObject(info);
            runInWriteTransaction(() -> settlePayosPayment(txnRef, true, null, rawJson, null));
            return new PayosReturnResponse(
                    true,
                    true,
                    "PAID",
                    context.orderCode(),
                    context.bookingCode(),
                    txnRef,
                    context.amount(),
                    "Xác nhận thanh toán thành công"
            );
        }

        if ("CANCELLED".equals(normalizedStatus) || "EXPIRED".equals(normalizedStatus)) {
            String rawJson = serializeObject(info);
            runInWriteTransaction(() -> settlePayosPayment(txnRef, false, null, rawJson, normalizedStatus));
            return new PayosReturnResponse(
                    true,
                    false,
                    normalizedStatus,
                    context.orderCode(),
                    context.bookingCode(),
                    txnRef,
                    context.amount(),
                    "Thanh toán thất bại hoặc đã bị hủy (" + normalizedStatus + ")"
            );
        }

        // Only PayOS authoritative CANCELLED/EXPIRED status settles failure; cancel=true on PENDING stays non-mutating.
        String message = Boolean.TRUE.equals(cancel)
                ? "Đã ghi nhận yêu cầu hủy thanh toán, đang chờ xác nhận từ cổng thanh toán (" + normalizedStatus + ")"
                : "Trạng thái thanh toán hiện tại: " + normalizedStatus;
        return new PayosReturnResponse(
                true,
                false,
                normalizedStatus,
                context.orderCode(),
                context.bookingCode(),
                txnRef,
                context.amount(),
                message
        );
    }

    /**
     * Processes PayOS server-to-server webhooks with HMAC-SHA256 verification and canonical locking.
     */
    @Transactional
    public PayosWebhookResponse handlePayosWebhook(PayosWebhookRequest payload) {
        if (payload == null
                || payload.data() == null
                || !payosService.verifyWebhookSignature(payload.data(), payload.signature())) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Chữ ký webhook PayOS không hợp lệ");
        }

        Long orderCode = parsePositiveLong(payload.data().get("orderCode"));
        Long amount = parsePositiveLong(payload.data().get("amount"));
        if (orderCode == null || amount == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Dữ liệu webhook PayOS không hợp lệ");
        }

        String txnRef = String.valueOf(orderCode);
        String payloadCode = InputValidationSupport.normalizeOptionalText(payload.code());
        Object rawDataCode = payload.data().get("code");
        String dataCode = rawDataCode != null
                ? InputValidationSupport.normalizeOptionalText(String.valueOf(rawDataCode))
                : null;
        boolean gatewaySuccess = Boolean.TRUE.equals(payload.success())
                && "00".equals(payloadCode)
                && ("00".equals(dataCode) || dataCode == null);
        String failureReason = dataCode != null ? dataCode : payloadCode;

        SettlementOutcome outcome = settlePayosPayment(
                txnRef,
                gatewaySuccess,
                amount,
                serializeObject(payload),
                failureReason
        );

        return switch (outcome) {
            case NOT_FOUND -> new PayosWebhookResponse(false, "Payment not found");
            case ALREADY_SETTLED -> new PayosWebhookResponse(true, "Order already confirmed");
            case SETTLED -> new PayosWebhookResponse(true, "Webhook processed");
        };
    }

    /**
     * Collects the remaining 70% booking balance either immediately via CASH or as a PENDING PayOS VietQR link.
     */
    @Transactional
    public BalancePaymentResponse recordBookingBalancePayment(
            String bookingCode,
            BalancePaymentRequest request
    ) {
        String normalizedCode = InputValidationSupport.normalizeOptionalText(bookingCode);
        if (normalizedCode == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn");
        }

        Booking booking = bookingRepository.findByCodeForUpdate(normalizedCode)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));

        if (!ALLOWED_BALANCE_BOOKING_STATUSES.contains(booking.getStatus())) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Không thể thu phần tiền còn lại cho lịch hẹn ở trạng thái: " + booking.getStatus()
            );
        }

        if (request == null || request.provider() == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Phương thức thanh toán không được để trống");
        }
        if (request.provider() == PaymentProvider.COD) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Thanh toán phần còn lại của lịch hẹn chỉ hỗ trợ tiền mặt (CASH) hoặc PayOS");
        }

        long remaining = booking.getTotalAmount() - paymentRepository.sumSuccessfulAmountByBookingId(booking.getId());
        if (remaining <= 0) {
            throw new AppException(ErrorCode.CONFLICT, "Lịch hẹn đã được thanh toán đầy đủ");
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
            String txnRef = generateCashTxnRef(booking.getCode());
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
            return new BalancePaymentResponse(PaymentResponse.from(saved), null, null);
        }

        long payosOrderCode = generatePayosOrderCode();
        String txnRef = String.valueOf(payosOrderCode);
        payment.setTxnRef(txnRef);
        payment.setStatus(PaymentStatus.PENDING);
        Payment saved = paymentRepository.saveAndFlush(payment);

        PayosPaymentLinkResult link = payosService.createPaymentLink(
                payosOrderCode,
                remaining,
                "MochiPet " + booking.getCode()
        );
        return new BalancePaymentResponse(PaymentResponse.from(saved), link.checkoutUrl(), link.qrCode());
    }

    /**
     * Retrieves a payment transaction by {@code txnRef} for the owning customer or admin/sales staff.
     */
    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long userId, UserRole role, String txnRef) {
        String normalizedTxnRef = InputValidationSupport.normalizeOptionalText(txnRef);
        if (normalizedTxnRef == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy giao dịch thanh toán");
        }

        Payment payment = paymentRepository.findByTxnRef(normalizedTxnRef)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy giao dịch thanh toán"));

        boolean isStaff = role == UserRole.ADMIN || role == UserRole.SALES;
        boolean isOrderOwner = userId != null
                && payment.getOrder() != null
                && payment.getOrder().getUser().getId().equals(userId);
        boolean isBookingCustomer = userId != null
                && payment.getBooking() != null
                && payment.getBooking().getCustomer().getId().equals(userId);
        if (!isStaff && !isOrderOwner && !isBookingCustomer) {
            throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền truy cập");
        }

        return PaymentResponse.from(payment);
    }

    /**
     * Allows the owning customer to submit or update their refund destination bank account while a payment is {@code REFUND_PENDING}.
     */
    @Transactional
    public PaymentResponse updateRefundBankInfo(Long userId, Long paymentId, RefundBankInfoRequest request) {
        LockedPaymentContext context = lockParentAndPayment(paymentId);
        Order order = context.order();
        Booking booking = context.booking();
        Payment payment = context.payment();

        boolean isOrderOwner = userId != null
                && order != null
                && order.getUser().getId().equals(userId);
        boolean isBookingCustomer = userId != null
                && booking != null
                && booking.getCustomer().getId().equals(userId);
        if (!isOrderOwner && !isBookingCustomer) {
            throw new AppException(
                    ErrorCode.FORBIDDEN,
                    "Bạn không có quyền cập nhật thông tin hoàn tiền cho giao dịch này"
            );
        }

        if (payment.getStatus() != PaymentStatus.REFUND_PENDING) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Chỉ có thể cập nhật tài khoản nhận hoàn tiền khi giao dịch đang chờ hoàn tiền"
            );
        }

        PaymentRefundSupport.applyRefundBankInfo(payment, request, Instant.now(clock));
        Payment saved = paymentRepository.saveAndFlush(payment);
        if (order != null || booking != null) {
            eventPublisher.publishEvent(PaymentRefundSupport.buildRefundBankUpdatedAlert(order, booking, saved));
        }
        return PaymentResponse.from(saved);
    }

    /**
     * Confirms a manual refund for a {@code REFUND_PENDING} order or booking payment.
     */
    @Transactional
    public PaymentResponse confirmRefund(Long paymentId) {
        LockedPaymentContext context = lockParentAndPayment(paymentId);
        Order order = context.order();
        Booking booking = context.booking();
        Payment payment = context.payment();

        if (payment.getStatus() != PaymentStatus.REFUND_PENDING) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Không thể hoàn tiền cho giao dịch ở trạng thái: " + payment.getStatus()
            );
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundedAt(Instant.now(clock));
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

    private LockedPaymentContext lockParentAndPayment(Long paymentId) {
        if (paymentId == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy giao dịch thanh toán");
        }

        // Lock parent (Order or Booking) before Payment to enforce canonical lock order.
        Long orderId = paymentRepository.findOrderIdById(paymentId).orElse(null);
        Long bookingId = orderId == null ? paymentRepository.findBookingIdById(paymentId).orElse(null) : null;

        Order order = null;
        Booking booking = null;
        if (orderId != null) {
            order = orderRepository.findByIdForUpdate(orderId)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));
        } else if (bookingId != null) {
            booking = bookingRepository.findByIdForUpdate(bookingId)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));
        }

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy giao dịch thanh toán"));
        return new LockedPaymentContext(order, booking, payment);
    }

    private record LockedPaymentContext(Order order, Booking booking, Payment payment) {
    }

    private PayosCreateResponse createOrderPayosPayment(Long userId, String orderCode) {
        Order order = orderRepository.findByCodeForUpdate(orderCode)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));
        if (!order.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng");
        }

        if (order.getPaymentMethod() != PaymentMethod.PAYOS
                || order.getStatus() != OrderStatus.PENDING_PAYMENT
                || order.getPaymentStatus() != OrderPaymentStatus.PENDING) {
            throw new AppException(ErrorCode.CONFLICT, "Đơn hàng không đủ điều kiện thanh toán qua PayOS");
        }
        if (order.getTotal() == null || order.getTotal() <= 0) {
            throw new AppException(ErrorCode.CONFLICT, "Tổng tiền đơn hàng phải lớn hơn 0");
        }

        markPendingPaymentsFailed(paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()), null);

        long payosOrderCode = generatePayosOrderCode();
        String txnRef = String.valueOf(payosOrderCode);
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setPaymentType(PaymentType.ORDER_FULL);
        payment.setProvider(PaymentProvider.PAYOS);
        payment.setTxnRef(txnRef);
        payment.setAmount(order.getTotal());
        payment.setStatus(PaymentStatus.PENDING);
        paymentRepository.saveAndFlush(payment);

        PayosPaymentLinkResult link = payosService.createPaymentLink(
                payosOrderCode,
                order.getTotal(),
                "MochiPet " + order.getCode()
        );
        return new PayosCreateResponse(
                link.checkoutUrl(),
                link.qrCode(),
                link.paymentLinkId(),
                txnRef,
                link.orderCode(),
                order.getTotal(),
                order.getCode(),
                null
        );
    }

    private PayosCreateResponse createBookingDepositPayosPayment(Long userId, String bookingCode) {
        Booking booking = bookingRepository.findByCodeForUpdate(bookingCode)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));
        if (!booking.getCustomer().getId().equals(userId)) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn");
        }

        Instant now = Instant.now(clock);
        if (booking.getStatus() != BookingStatus.PENDING_DEPOSIT
                || booking.getHoldExpiresAt() == null
                || booking.getHoldExpiresAt().isBefore(now)) {
            throw new AppException(ErrorCode.CONFLICT, "Lịch hẹn không đủ điều kiện thanh toán tiền cọc");
        }
        if (booking.getDepositAmount() == null || booking.getDepositAmount() <= 0) {
            throw new AppException(ErrorCode.CONFLICT, "Số tiền đặt cọc lịch hẹn phải lớn hơn 0");
        }

        markPendingPaymentsFailed(
                paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId()),
                PaymentType.BOOKING_DEPOSIT
        );

        long payosOrderCode = generatePayosOrderCode();
        String txnRef = String.valueOf(payosOrderCode);
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setPaymentType(PaymentType.BOOKING_DEPOSIT);
        payment.setProvider(PaymentProvider.PAYOS);
        payment.setTxnRef(txnRef);
        payment.setAmount(booking.getDepositAmount());
        payment.setStatus(PaymentStatus.PENDING);
        paymentRepository.saveAndFlush(payment);

        PayosPaymentLinkResult link = payosService.createPaymentLink(
                payosOrderCode,
                booking.getDepositAmount(),
                "MochiPet " + booking.getCode()
        );
        return new PayosCreateResponse(
                link.checkoutUrl(),
                link.qrCode(),
                link.paymentLinkId(),
                txnRef,
                link.orderCode(),
                booking.getDepositAmount(),
                null,
                booking.getCode()
        );
    }

    /**
     * Settles a PayOS payment idempotently using canonical lock ordering (orders/bookings -> payments).
     */
    protected SettlementOutcome settlePayosPayment(
            String txnRef,
            boolean gatewaySuccess,
            Long expectedAmount,
            String rawResponse,
            String failureReason
    ) {
        // Resolve scalar parent ID before locking so canonical lock order prevents 40P01 deadlocks.
        Long orderId = paymentRepository.findOrderIdByTxnRef(txnRef).orElse(null);
        Long bookingId = orderId == null ? paymentRepository.findBookingIdByTxnRef(txnRef).orElse(null) : null;
        if (orderId == null && bookingId == null) {
            return SettlementOutcome.NOT_FOUND;
        }

        Order order = orderId != null ? orderRepository.findByIdForUpdate(orderId).orElse(null) : null;
        Booking booking = bookingId != null ? bookingRepository.findByIdForUpdate(bookingId).orElse(null) : null;
        if (order == null && booking == null) {
            return SettlementOutcome.NOT_FOUND;
        }

        Payment payment = paymentRepository.findByTxnRefForUpdate(txnRef).orElse(null);
        if (payment == null) {
            return SettlementOutcome.NOT_FOUND;
        }

        if (expectedAmount != null && !expectedAmount.equals(payment.getAmount())) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Số tiền trong webhook PayOS không khớp với giao dịch");
        }

        if (order != null) {
            return settleOrderPayment(order, payment, gatewaySuccess, rawResponse, failureReason);
        }
        return settleBookingPayment(booking, payment, gatewaySuccess, rawResponse);
    }

    private SettlementOutcome settleOrderPayment(
            Order order,
            Payment payment,
            boolean gatewaySuccess,
            String rawResponse,
            String failureReason
    ) {
        if (payment.getStatus() != PaymentStatus.PENDING || order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return SettlementOutcome.ALREADY_SETTLED;
        }

        payment.setRawResponse(rawResponse);

        if (gatewaySuccess) {
            Instant now = Instant.now(clock);
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(now);
            if (order.getOrderChannel() == OrderChannel.POS) {
                order.setStatus(OrderStatus.COMPLETED);
                if (order.getDeliveredAt() == null) {
                    order.setDeliveredAt(now);
                }
            } else {
                order.setStatus(OrderStatus.CONFIRMED);
            }
            order.setPaymentStatus(OrderPaymentStatus.PAID);
            paymentRepository.saveAndFlush(payment);
            orderRepository.saveAndFlush(order);
            if (order.getOrderChannel() == OrderChannel.POS) {
                orderService.recordOrderMembershipSpend(order);
            } else {
                publishOrderNotification(
                        order,
                        "Thanh toán đơn hàng thành công",
                        "Đơn hàng " + order.getCode() + " đã thanh toán PayOS thành công và được xác nhận."
                );
            }
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            order.setStatus(OrderStatus.CANCELLED);
            order.setPaymentStatus(OrderPaymentStatus.FAILED);
            // Flush both entities before restoreStockForOrder invokes clearAutomatically=true bulk stock update.
            paymentRepository.saveAndFlush(payment);
            orderRepository.saveAndFlush(order);

            String note = "Hủy/thất bại thanh toán PayOS (" + (failureReason != null ? failureReason : "unknown") + ")";
            orderService.releaseVoucherForOrder(order);
            orderService.restoreStockForOrder(order, order.getUser(), note);
            if (order.getOrderChannel() != OrderChannel.POS) {
                publishOrderNotification(
                        order,
                        "Thanh toán đơn hàng thất bại",
                        "Thanh toán PayOS cho đơn hàng " + order.getCode() + " không thành công. Đơn hàng đã được hủy."
                );
            }
        }

        return SettlementOutcome.SETTLED;
    }

    private SettlementOutcome settleBookingPayment(
            Booking booking,
            Payment payment,
            boolean gatewaySuccess,
            String rawResponse
    ) {
        if (payment.getStatus() != PaymentStatus.PENDING) {
            return SettlementOutcome.ALREADY_SETTLED;
        }

        payment.setRawResponse(rawResponse);

        if (payment.getPaymentType() == PaymentType.BOOKING_DEPOSIT) {
            if (booking.getStatus() != BookingStatus.PENDING_DEPOSIT) {
                // Never resurrect an EXPIRED or CANCELLED booking on a late deposit callback.
                payment.setStatus(PaymentStatus.FAILED);
                paymentRepository.saveAndFlush(payment);
                return SettlementOutcome.ALREADY_SETTLED;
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
                return SettlementOutcome.ALREADY_SETTLED;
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
            return SettlementOutcome.ALREADY_SETTLED;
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
                    "Số dư lịch hẹn " + booking.getCode() + " đã được thanh toán thành công qua PayOS."
            );
            publishStaffScheduleEvent(booking, "BALANCE_PAID");
        }
        return SettlementOutcome.SETTLED;
    }

    private PaymentReturnContext readPaymentReturnContext(String txnRef) {
        if (readOnlyTxTemplate != null) {
            return readOnlyTxTemplate.execute(status -> loadReturnContext(txnRef));
        }
        return loadReturnContext(txnRef);
    }

    private PaymentReturnContext loadReturnContext(String txnRef) {
        Payment payment = paymentRepository.findByTxnRef(txnRef).orElse(null);
        if (payment == null) {
            return null;
        }
        String orderCode = payment.getOrder() != null ? payment.getOrder().getCode() : null;
        String bookingCode = payment.getBooking() != null ? payment.getBooking().getCode() : null;
        return new PaymentReturnContext(orderCode, bookingCode, payment.getAmount());
    }

    private void runInWriteTransaction(Runnable action) {
        if (writeTxTemplate != null) {
            writeTxTemplate.executeWithoutResult(status -> action.run());
        } else {
            action.run();
        }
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

    private String serializeObject(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new AppException(ErrorCode.INTERNAL_ERROR, "Không thể xử lý dữ liệu PayOS");
        }
    }

    private long generatePayosOrderCode() {
        return (Instant.now(clock).toEpochMilli() / 100L) * 10_000L + SECURE_RANDOM.nextInt(10_000);
    }

    private static Long parsePositiveLong(Object value) {
        if (value == null) {
            return null;
        }
        long parsed;
        if (value instanceof Number number) {
            parsed = number.longValue();
        } else {
            String text = InputValidationSupport.normalizeOptionalText(String.valueOf(value));
            if (text == null) {
                return null;
            }
            try {
                parsed = Long.parseLong(text);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return parsed > 0 ? parsed : null;
    }

    private static String generateCashTxnRef(String code) {
        byte[] randomBytes = new byte[4];
        SECURE_RANDOM.nextBytes(randomBytes);
        String candidate = "CASH-" + code.toUpperCase(Locale.ROOT) + "-" + UPPER_HEX.formatHex(randomBytes);
        return candidate.length() <= 64 ? candidate : candidate.substring(0, 64);
    }

    protected enum SettlementOutcome {
        NOT_FOUND,
        ALREADY_SETTLED,
        SETTLED
    }

    private record PaymentReturnContext(
            String orderCode,
            String bookingCode,
            long amount
    ) {
    }
}
