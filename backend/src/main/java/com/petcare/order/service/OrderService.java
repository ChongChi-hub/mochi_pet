package com.petcare.order.service;

import com.petcare.catalog.domain.InventoryMovement;
import com.petcare.catalog.domain.InventoryMovementReason;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.repository.InventoryMovementRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.notification.event.OrderNotificationEvent;
import com.petcare.order.domain.Cart;
import com.petcare.order.domain.CartItem;
import com.petcare.order.domain.Order;
import com.petcare.order.domain.OrderItem;
import com.petcare.order.domain.OrderPaymentStatus;
import com.petcare.order.domain.OrderStatus;
import com.petcare.order.domain.PaymentMethod;
import com.petcare.order.dto.CheckoutRequest;
import com.petcare.order.dto.OrderDetailResponse;
import com.petcare.order.dto.OrderItemResponse;
import com.petcare.order.dto.OrderSummaryResponse;
import com.petcare.order.dto.UpdateOrderStatusRequest;
import com.petcare.order.repository.CartItemRepository;
import com.petcare.order.repository.CartRepository;
import com.petcare.order.repository.OrderItemRepository;
import com.petcare.order.repository.OrderRepository;
import com.petcare.payment.domain.Payment;
import com.petcare.payment.domain.PaymentProvider;
import com.petcare.payment.domain.PaymentStatus;
import com.petcare.payment.domain.PaymentType;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.user.domain.Address;
import com.petcare.user.domain.User;
import com.petcare.user.repository.AddressRepository;
import com.petcare.user.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for customer order checkout, atomic stock deduction, cancellation,
 * admin/sales fulfillment transitions, and overdue PayOS expiration.
 */
@Service
public class OrderService {

    private static final long FREE_SHIPPING_THRESHOLD = 500_000L;
    private static final long STANDARD_SHIPPING_FEE = 30_000L;
    private static final int MAX_PAGE_SIZE = 100;
    private static final String ORDER_CODE_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final DateTimeFormatter ORDER_DATE_FORMATTER =
            DateTimeFormatter.BASIC_ISO_DATE.withZone(ZoneOffset.UTC);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final Set<OrderStatus> CUSTOMER_CANCELLABLE_STATUSES = EnumSet.of(
            OrderStatus.PENDING_PAYMENT,
            OrderStatus.CONFIRMED,
            OrderStatus.PROCESSING
    );

    private static final Map<OrderStatus, Set<OrderStatus>> ADMIN_ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, EnumSet.of(OrderStatus.SHIPPING, OrderStatus.CANCELLED),
            OrderStatus.SHIPPING, EnumSet.of(OrderStatus.COMPLETED)
    );

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OrderService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PaymentRepository paymentRepository,
            ProductVariantRepository productVariantRepository,
            InventoryMovementRepository inventoryMovementRepository,
            AddressRepository addressRepository,
            UserRepository userRepository
    ) {
        this(
                cartRepository,
                cartItemRepository,
                orderRepository,
                orderItemRepository,
                paymentRepository,
                productVariantRepository,
                inventoryMovementRepository,
                addressRepository,
                userRepository,
                event -> {}
        );
    }

    @Autowired
    public OrderService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PaymentRepository paymentRepository,
            ProductVariantRepository productVariantRepository,
            InventoryMovementRepository inventoryMovementRepository,
            AddressRepository addressRepository,
            UserRepository userRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentRepository = paymentRepository;
        this.productVariantRepository = productVariantRepository;
        this.inventoryMovementRepository = inventoryMovementRepository;
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Checks out the customer's cart into a new order with server-calculated VND pricing and atomic stock deduction.
     */
    @Transactional
    public OrderDetailResponse checkout(Long userId, CheckoutRequest request) {
        requireUserId(userId);
        if (!userRepository.existsById(userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }

        ShippingSnapshot shipping = resolveShippingSnapshot(userId, request);

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.VALIDATION_ERROR, "Cart is empty"));
        Long cartId = cart.getId();

        List<CartItem> cartItems = cartItemRepository.findWithVariantAndProductByCartIdOrderByIdAsc(cartId);
        if (cartItems.isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Cart is empty");
        }

        List<CheckoutItemSnapshot> snapshots = new ArrayList<>(cartItems.size());
        long subtotal = 0L;
        for (CartItem cartItem : cartItems) {
            ProductVariant variant = cartItem.getVariant();
            Product product = variant.getProduct();
            if (product.getStatus() != ProductStatus.ACTIVE || product.getDeletedAt() != null) {
                throw new AppException(ErrorCode.OUT_OF_STOCK, "Product is no longer available: " + product.getName());
            }
            long unitPrice = variant.getPrice();
            int quantity = cartItem.getQuantity();
            subtotal = Math.addExact(subtotal, Math.multiplyExact(unitPrice, (long) quantity));
            snapshots.add(new CheckoutItemSnapshot(
                    variant.getId(),
                    product.getName(),
                    variant.getName(),
                    variant.getSku(),
                    unitPrice,
                    quantity
            ));
        }

        // Lock variants in ascending ID order to prevent cross-item transaction deadlocks.
        snapshots.sort(Comparator.comparing(CheckoutItemSnapshot::variantId));
        for (CheckoutItemSnapshot item : snapshots) {
            int updated = productVariantRepository.decrementStockIfAvailable(item.variantId(), item.quantity());
            if (updated == 0) {
                throw new AppException(ErrorCode.OUT_OF_STOCK, "Insufficient stock for variant: " + item.sku());
            }
        }

        long shippingFee = subtotal >= FREE_SHIPPING_THRESHOLD ? 0L : STANDARD_SHIPPING_FEE;
        long discount = 0L;
        long total = Math.addExact(subtotal, shippingFee);

        User customerRef = userRepository.getReferenceById(userId);
        Order order = new Order();
        order.setCode(generateOrderCode());
        order.setUser(customerRef);
        order.setStatus(request.paymentMethod() == PaymentMethod.COD
                ? OrderStatus.CONFIRMED
                : OrderStatus.PENDING_PAYMENT);
        order.setSubtotal(subtotal);
        order.setShippingFee(shippingFee);
        order.setDiscount(discount);
        order.setTotal(total);
        order.setReceiverName(shipping.receiverName());
        order.setReceiverPhone(shipping.receiverPhone());
        order.setShippingAddress(shipping.shippingAddress());
        order.setPaymentMethod(request.paymentMethod());
        order.setPaymentStatus(OrderPaymentStatus.PENDING);
        order.setNote(InputValidationSupport.normalizeOptionalText(request.note()));
        Order savedOrder = orderRepository.saveAndFlush(order);

        List<OrderItem> orderItems = new ArrayList<>(snapshots.size());
        List<InventoryMovement> movements = new ArrayList<>(snapshots.size());
        for (CheckoutItemSnapshot item : snapshots) {
            ProductVariant variantRef = productVariantRepository.getReferenceById(item.variantId());

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(savedOrder);
            orderItem.setVariant(variantRef);
            orderItem.setProductName(item.productName());
            orderItem.setVariantName(item.variantName());
            orderItem.setSku(item.sku());
            orderItem.setUnitPrice(item.unitPrice());
            orderItem.setQuantity(item.quantity());
            orderItems.add(orderItem);

            InventoryMovement movement = new InventoryMovement();
            movement.setVariant(variantRef);
            movement.setDelta(-item.quantity());
            movement.setReason(InventoryMovementReason.ORDER);
            movement.setRefId(savedOrder.getId());
            movement.setNote("Order " + savedOrder.getCode());
            movement.setCreatedBy(customerRef);
            movements.add(movement);
        }

        List<OrderItem> savedItems = orderItemRepository.saveAllAndFlush(orderItems);
        inventoryMovementRepository.saveAllAndFlush(movements);

        cartItemRepository.deleteByCartId(cartId);
        cartItemRepository.flush();

        if (savedOrder.getPaymentMethod() == PaymentMethod.COD) {
            publishOrderNotification(
                    savedOrder,
                    "Đặt hàng thành công",
                    "Đơn hàng " + savedOrder.getCode() + " đã được xác nhận thanh toán khi nhận hàng (COD)."
            );
        } else {
            publishOrderNotification(
                    savedOrder,
                    "Đơn hàng chờ thanh toán",
                    "Đơn hàng " + savedOrder.getCode() + " đã được tạo. Vui lòng hoàn tất thanh toán PayOS."
            );
        }

        List<OrderItemResponse> itemResponses = savedItems.stream()
                .map(OrderItemResponse::from)
                .toList();
        return OrderDetailResponse.from(
                savedOrder,
                itemResponses,
                null,
                isCustomerCancellable(savedOrder.getStatus())
        );
    }

    /**
     * Lists paginated orders belonging to the authenticated customer, optionally filtered by status.
     */
    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> listCustomerOrders(Long userId, OrderStatus status, int page, int size) {
        requireUserId(userId);
        Pageable pageable = buildPageable(page, size);
        Page<Order> orderPage = status != null
                ? orderRepository.findByUserIdAndStatusOrderByCreatedAtDescIdDesc(userId, status, pageable)
                : orderRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
        return toOrderSummaryPage(orderPage);
    }

    /**
     * Retrieves full details for a single order owned by the authenticated customer.
     */
    @Transactional(readOnly = true)
    public OrderDetailResponse getCustomerOrder(Long userId, String code) {
        requireUserId(userId);
        Order order = orderRepository.findByCodeAndUserId(normalizeCode(code), userId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Order not found"));
        return buildOrderDetailResponse(order);
    }

    /**
     * Cancels a customer's own order when in PENDING_PAYMENT, CONFIRMED, or PROCESSING,
     * restoring stock and updating any associated payments.
     */
    @Transactional
    public OrderDetailResponse cancelCustomerOrder(Long userId, String code) {
        requireUserId(userId);
        Order order = orderRepository.findByCodeAndUserIdForUpdate(normalizeCode(code), userId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Order not found"));

        if (!isCustomerCancellable(order.getStatus())) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Order cannot be cancelled in status: " + order.getStatus()
            );
        }

        User actor = userRepository.getReferenceById(userId);
        return cancelOrderInternal(order, actor, "Customer cancelled order " + order.getCode());
    }

    /**
     * Lists paginated orders for admin/sales with optional status, payment method, and text filters.
     */
    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> listAdminOrders(
            OrderStatus status,
            PaymentMethod paymentMethod,
            String query,
            int page,
            int size
    ) {
        Pageable pageable = buildSortedPageable(page, size);
        String normalizedQuery = InputValidationSupport.normalizeOptionalText(query);

        Specification<Order> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (paymentMethod != null) {
                predicates.add(cb.equal(root.get("paymentMethod"), paymentMethod));
            }
            if (normalizedQuery != null) {
                String pattern = "%" + escapeLike(normalizedQuery.toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("code")), pattern, '!'),
                        cb.like(cb.lower(root.get("receiverName")), pattern, '!'),
                        cb.like(cb.lower(root.get("receiverPhone")), pattern, '!')
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return toOrderSummaryPage(orderRepository.findAll(spec, pageable));
    }

    /**
     * Retrieves full details for any order by code for admin or sales staff.
     */
    @Transactional(readOnly = true)
    public OrderDetailResponse getAdminOrder(String code) {
        Order order = orderRepository.findByCode(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Order not found"));
        return buildOrderDetailResponse(order);
    }

    /**
     * Advances or cancels an order according to the admin/sales state machine, recording COD settlement on completion.
     */
    @Transactional
    public OrderDetailResponse updateAdminOrderStatus(
            String code,
            UpdateOrderStatusRequest request,
            AuthPrincipal principal
    ) {
        Order order = orderRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Order not found"));

        OrderStatus currentStatus = order.getStatus();
        OrderStatus targetStatus = request.status();
        Set<OrderStatus> allowedTargets = ADMIN_ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of());
        if (!allowedTargets.contains(targetStatus)) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Invalid order status transition from " + currentStatus + " to " + targetStatus
            );
        }

        User actor = (principal != null && principal.userId() != null)
                ? userRepository.getReferenceById(principal.userId())
                : null;

        if (targetStatus == OrderStatus.CANCELLED) {
            return cancelOrderInternal(order, actor, "Staff cancelled order " + order.getCode());
        }

        order.setStatus(targetStatus);
        if (targetStatus == OrderStatus.COMPLETED
                && order.getPaymentMethod() == PaymentMethod.COD
                && order.getPaymentStatus() != OrderPaymentStatus.PAID) {
            order.setPaymentStatus(OrderPaymentStatus.PAID);

            Payment codPayment = new Payment();
            codPayment.setOrder(order);
            codPayment.setPaymentType(PaymentType.ORDER_FULL);
            codPayment.setProvider(PaymentProvider.COD);
            codPayment.setTxnRef("COD-" + order.getCode());
            codPayment.setAmount(order.getTotal());
            codPayment.setStatus(PaymentStatus.SUCCESS);
            codPayment.setPaidAt(Instant.now());
            paymentRepository.saveAndFlush(codPayment);
        }

        Order savedOrder = orderRepository.saveAndFlush(order);
        publishAdminOrderStatusNotification(savedOrder, targetStatus);
        return buildOrderDetailResponse(savedOrder);
    }

    /**
     * Restores inventory stock for all items in an order and records immutable CANCEL ledger entries.
     * Reused by cancellation, overdue PayOS expiration, and failed PayOS webhook/return callbacks.
     */
    @Transactional
    public void restoreStockForOrder(Order order, User actor, String note) {
        Long orderId = order.getId();
        Long actorId = actor != null ? actor.getId() : null;
        List<OrderItem> orderItems = orderItemRepository.findByOrderIdOrderByIdAsc(orderId);
        if (orderItems.isEmpty()) {
            return;
        }

        List<VariantQty> variantQuantities = orderItems.stream()
                .map(item -> new VariantQty(item.getVariant().getId(), item.getQuantity()))
                .sorted(Comparator.comparing(VariantQty::variantId))
                .toList();

        for (VariantQty vq : variantQuantities) {
            productVariantRepository.incrementStock(vq.variantId(), vq.quantity());
        }

        User actorRef = actorId != null ? userRepository.getReferenceById(actorId) : null;
        String normalizedNote = InputValidationSupport.normalizeOptionalText(note);
        List<InventoryMovement> movements = new ArrayList<>(variantQuantities.size());
        for (VariantQty vq : variantQuantities) {
            InventoryMovement movement = new InventoryMovement();
            movement.setVariant(productVariantRepository.getReferenceById(vq.variantId()));
            movement.setDelta(vq.quantity());
            movement.setReason(InventoryMovementReason.CANCEL);
            movement.setRefId(orderId);
            movement.setNote(normalizedNote);
            movement.setCreatedBy(actorRef);
            movements.add(movement);
        }
        inventoryMovementRepository.saveAllAndFlush(movements);
    }

    /**
     * Cancels overdue PENDING_PAYMENT PayOS orders older than {@code cutoff}, marks pending payments FAILED,
     * and restores reserved stock.
     */
    @Transactional
    public int expireOverduePendingPayosOrders(Instant cutoff) {
        List<Order> candidates = orderRepository.findByStatusAndPaymentMethodAndCreatedAtBefore(
                OrderStatus.PENDING_PAYMENT,
                PaymentMethod.PAYOS,
                cutoff
        );
        if (candidates.isEmpty()) {
            return 0;
        }

        List<Long> candidateIds = candidates.stream().map(Order::getId).toList();
        int expiredCount = 0;
        for (Long orderId : candidateIds) {
            Order order = orderRepository.findByIdForUpdate(orderId).orElse(null);
            if (order == null
                    || order.getStatus() != OrderStatus.PENDING_PAYMENT
                    || order.getPaymentMethod() != PaymentMethod.PAYOS) {
                continue;
            }

            markPendingPaymentsFailed(orderId);
            order.setStatus(OrderStatus.CANCELLED);
            order.setPaymentStatus(OrderPaymentStatus.FAILED);
            // Flush Order and Payment before restoreStockForOrder invokes clearAutomatically=true bulk stock update.
            Order savedOrder = orderRepository.saveAndFlush(order);
            restoreStockForOrder(savedOrder, null, "Expired pending PayOS order " + savedOrder.getCode());
            publishOrderNotification(
                    savedOrder,
                    "Đơn hàng hết hạn thanh toán",
                    "Đơn hàng " + savedOrder.getCode() + " đã tự động hủy do quá thời hạn thanh toán PayOS."
            );
            expiredCount++;
        }
        return expiredCount;
    }

    private OrderDetailResponse cancelOrderInternal(Order order, User actor, String note) {
        Long orderId = order.getId();
        OrderPaymentStatus currentPaymentStatus = order.getPaymentStatus();

        if (currentPaymentStatus == OrderPaymentStatus.PAID) {
            List<Payment> payments = paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
            List<Payment> toUpdate = new ArrayList<>();
            for (Payment payment : payments) {
                if (payment.getStatus() == PaymentStatus.SUCCESS) {
                    payment.setStatus(PaymentStatus.REFUND_PENDING);
                    toUpdate.add(payment);
                }
            }
            if (!toUpdate.isEmpty()) {
                paymentRepository.saveAllAndFlush(toUpdate);
            }
        } else if (currentPaymentStatus == OrderPaymentStatus.PENDING) {
            markPendingPaymentsFailed(orderId);
            order.setPaymentStatus(OrderPaymentStatus.FAILED);
        }

        order.setStatus(OrderStatus.CANCELLED);
        // Flush Order and Payment before restoreStockForOrder invokes clearAutomatically=true bulk stock update.
        Order savedOrder = orderRepository.saveAndFlush(order);

        restoreStockForOrder(savedOrder, actor, note);
        String cancelContent = currentPaymentStatus == OrderPaymentStatus.PAID
                ? "Đơn hàng " + savedOrder.getCode() + " đã được hủy và đang chờ hoàn tiền."
                : "Đơn hàng " + savedOrder.getCode() + " đã được hủy.";
        publishOrderNotification(savedOrder, "Đơn hàng đã bị hủy", cancelContent);
        return buildOrderDetailResponse(savedOrder);
    }

    private void publishAdminOrderStatusNotification(Order order, OrderStatus targetStatus) {
        switch (targetStatus) {
            case PROCESSING -> publishOrderNotification(
                    order,
                    "Đơn hàng đang được xử lý",
                    "Đơn hàng " + order.getCode() + " đang được chuẩn bị tại Mochi Pet."
            );
            case SHIPPING -> publishOrderNotification(
                    order,
                    "Đơn hàng đang giao",
                    "Đơn hàng " + order.getCode() + " đã được bàn giao cho đơn vị vận chuyển."
            );
            case COMPLETED -> publishOrderNotification(
                    order,
                    "Đơn hàng hoàn tất",
                    "Đơn hàng " + order.getCode() + " đã giao thành công. Cảm ơn bạn đã mua sắm tại Mochi Pet!"
            );
            default -> publishOrderNotification(
                    order,
                    "Cập nhật trạng thái đơn hàng",
                    "Đơn hàng " + order.getCode() + " đã chuyển sang trạng thái " + targetStatus + "."
            );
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

    private void markPendingPaymentsFailed(Long orderId) {
        List<Payment> payments = paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
        List<Payment> toUpdate = new ArrayList<>();
        for (Payment payment : payments) {
            if (payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.FAILED);
                toUpdate.add(payment);
            }
        }
        if (!toUpdate.isEmpty()) {
            paymentRepository.saveAllAndFlush(toUpdate);
        }
    }

    private Page<OrderSummaryResponse> toOrderSummaryPage(Page<Order> orderPage) {
        if (orderPage.isEmpty()) {
            return orderPage.map(order -> OrderSummaryResponse.from(order, 0));
        }

        List<Long> orderIds = orderPage.getContent().stream().map(Order::getId).toList();
        List<OrderItem> items = orderItemRepository.findByOrderIdInOrderByIdAsc(orderIds);
        Map<Long, Integer> itemCountByOrderId = new HashMap<>();
        for (OrderItem item : items) {
            itemCountByOrderId.merge(item.getOrder().getId(), item.getQuantity(), Integer::sum);
        }

        return orderPage.map(order -> OrderSummaryResponse.from(
                order,
                itemCountByOrderId.getOrDefault(order.getId(), 0)
        ));
    }

    private OrderDetailResponse buildOrderDetailResponse(Order order) {
        List<OrderItemResponse> itemResponses = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
                .map(OrderItemResponse::from)
                .toList();
        Payment latestPayment = paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .max(Comparator.comparing(Payment::getCreatedAt).thenComparing(Payment::getId))
                .orElse(null);
        return OrderDetailResponse.from(
                order,
                itemResponses,
                latestPayment,
                isCustomerCancellable(order.getStatus())
        );
    }

    private ShippingSnapshot resolveShippingSnapshot(Long userId, CheckoutRequest request) {
        if (request.addressId() != null) {
            Address address = addressRepository.findByIdAndUserId(request.addressId(), userId)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Address not found"));
            String fullAddress = String.join(
                    ", ",
                    address.getStreet().trim(),
                    address.getWard().trim(),
                    address.getDistrict().trim(),
                    address.getProvince().trim()
            );
            return new ShippingSnapshot(
                    address.getReceiverName().trim(),
                    address.getPhone().trim(),
                    fullAddress
            );
        }

        String receiverName = InputValidationSupport.normalizeOptionalText(request.receiverName());
        String receiverPhone = InputValidationSupport.normalizeOptionalText(request.receiverPhone());
        String shippingAddress = InputValidationSupport.normalizeOptionalText(request.shippingAddress());
        if (receiverName == null || receiverPhone == null || shippingAddress == null) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Receiver name, phone, and shipping address are required when addressId is omitted"
            );
        }
        return new ShippingSnapshot(receiverName, receiverPhone, shippingAddress);
    }

    private static boolean isCustomerCancellable(OrderStatus status) {
        return CUSTOMER_CANCELLABLE_STATUSES.contains(status);
    }

    private static void requireUserId(Long userId) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }
    }

    private static String normalizeCode(String code) {
        String normalized = InputValidationSupport.normalizeOptionalText(code);
        if (normalized == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Order not found");
        }
        return normalized;
    }

    private static Pageable buildPageable(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return PageRequest.of(safePage, safeSize);
    }

    private static Pageable buildSortedPageable(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))
        );
    }

    private static String generateOrderCode() {
        String datePart = ORDER_DATE_FORMATTER.format(Instant.now());
        StringBuilder suffix = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            suffix.append(ORDER_CODE_ALPHABET.charAt(SECURE_RANDOM.nextInt(ORDER_CODE_ALPHABET.length())));
        }
        return "ORD-" + datePart + "-" + suffix;
    }

    private static String escapeLike(String value) {
        return value
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private record ShippingSnapshot(String receiverName, String receiverPhone, String shippingAddress) {
    }

    private record CheckoutItemSnapshot(
            Long variantId,
            String productName,
            String variantName,
            String sku,
            long unitPrice,
            int quantity
    ) {
    }

    private record VariantQty(Long variantId, int quantity) {
    }
}
