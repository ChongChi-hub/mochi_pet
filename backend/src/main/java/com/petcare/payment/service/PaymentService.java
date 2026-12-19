package com.petcare.payment.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.validation.InputValidationSupport;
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
import com.petcare.payment.dto.PaymentResponse;
import com.petcare.payment.dto.VnpayCreateRequest;
import com.petcare.payment.dto.VnpayCreateResponse;
import com.petcare.payment.dto.VnpayIpnResponse;
import com.petcare.payment.dto.VnpayReturnResponse;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.user.domain.UserRole;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Payment orchestration for VNPay URL creation, non-mutating return verification,
 * idempotent IPN settlement, payment lookup, and admin refund confirmation.
 */
@Service
public class PaymentService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final HexFormat UPPER_HEX = HexFormat.of().withUpperCase();

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final VnpayService vnpayService;
    private final ObjectMapper objectMapper;

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            OrderService orderService,
            VnpayService vnpayService,
            ObjectMapper objectMapper
    ) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.orderService = orderService;
        this.vnpayService = vnpayService;
        this.objectMapper = objectMapper;
    }

    /**
     * Creates a new PENDING VNPay payment transaction for a customer's unpaid VNPay order
     * and returns the signed VNPay sandbox redirect URL.
     */
    @Transactional
    public VnpayCreateResponse createVnpayPayment(Long userId, VnpayCreateRequest request, String clientIp) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }
        String orderCode = InputValidationSupport.normalizeOptionalText(request.orderCode());
        if (orderCode == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Order not found");
        }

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

        markPendingPaymentsFailed(order.getId());

        String txnRef = generateTxnRef(order.getCode());
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setPaymentType(PaymentType.ORDER_FULL);
        payment.setProvider(PaymentProvider.VNPAY);
        payment.setTxnRef(txnRef);
        payment.setAmount(order.getTotal());
        payment.setStatus(PaymentStatus.PENDING);
        paymentRepository.saveAndFlush(payment);

        String paymentUrl = vnpayService.createPaymentUrl(txnRef, order.getTotal(), order.getCode(), clientIp);
        return new VnpayCreateResponse(paymentUrl, txnRef, order.getTotal(), order.getCode());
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

        String orderCode = txnRef == null
                ? null
                : paymentRepository.findByTxnRef(txnRef)
                        .map(payment -> payment.getOrder() != null ? payment.getOrder().getCode() : null)
                        .orElse(null);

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

        return new VnpayReturnResponse(verified, success, orderCode, txnRef, amount, responseCode, message);
    }

    /**
     * Processes VNPay server-to-server IPN callbacks idempotently with pessimistic locking.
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

        // Resolve scalar orderId before locking so canonical lock order (orders -> payments) prevents 40P01 deadlocks.
        Long orderId = paymentRepository.findOrderIdByTxnRef(txnRef).orElse(null);
        if (orderId == null) {
            return new VnpayIpnResponse("01", "Order not Found");
        }

        Order order = orderRepository.findByIdForUpdate(orderId).orElse(null);
        if (order == null) {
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

        if (payment.getStatus() != PaymentStatus.PENDING || order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return new VnpayIpnResponse("02", "Order already confirmed");
        }

        payment.setRawResponse(serializeParams(safeParams));

        String responseCode = InputValidationSupport.normalizeOptionalText(safeParams.get("vnp_ResponseCode"));
        String transactionStatus = InputValidationSupport.normalizeOptionalText(safeParams.get("vnp_TransactionStatus"));

        if ("00".equals(responseCode) && "00".equals(transactionStatus)) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(Instant.now());
            order.setStatus(OrderStatus.CONFIRMED);
            order.setPaymentStatus(OrderPaymentStatus.PAID);
            paymentRepository.saveAndFlush(payment);
            orderRepository.saveAndFlush(order);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            order.setStatus(OrderStatus.CANCELLED);
            order.setPaymentStatus(OrderPaymentStatus.FAILED);
            // Flush both entities before restoreStockForOrder invokes clearAutomatically=true bulk stock update.
            paymentRepository.saveAndFlush(payment);
            orderRepository.saveAndFlush(order);

            String note = "Hủy/thất bại thanh toán VNPay (" + (responseCode != null ? responseCode : "unknown") + ")";
            orderService.restoreStockForOrder(order, order.getUser(), note);
        }

        return new VnpayIpnResponse("00", "Confirm Success");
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
        boolean isOwner = userId != null
                && payment.getOrder() != null
                && payment.getOrder().getUser().getId().equals(userId);
        if (!isStaff && !isOwner) {
            throw new AppException(ErrorCode.FORBIDDEN, "Access denied");
        }

        return PaymentResponse.from(payment);
    }

    /**
     * Confirms a manual refund for a {@code REFUND_PENDING} payment and updates the linked order.
     */
    @Transactional
    public PaymentResponse confirmRefund(Long paymentId) {
        if (paymentId == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Payment not found");
        }

        // Lock Order before Payment to enforce canonical lock order (orders -> payments).
        Long orderId = paymentRepository.findOrderIdById(paymentId).orElse(null);
        Order order = null;
        if (orderId != null) {
            order = orderRepository.findByIdForUpdate(orderId)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Order not found"));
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
        return PaymentResponse.from(saved);
    }

    private void markPendingPaymentsFailed(Long orderId) {
        List<Payment> existing = paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
        List<Payment> toUpdate = new ArrayList<>();
        for (Payment payment : existing) {
            if (payment.getStatus() == PaymentStatus.PENDING) {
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

    private static String generateTxnRef(String orderCode) {
        byte[] randomBytes = new byte[4];
        SECURE_RANDOM.nextBytes(randomBytes);
        String candidate = "VNP-" + orderCode.toUpperCase(Locale.ROOT) + "-" + UPPER_HEX.formatHex(randomBytes);
        return candidate.length() <= 64 ? candidate : candidate.substring(0, 64);
    }
}
