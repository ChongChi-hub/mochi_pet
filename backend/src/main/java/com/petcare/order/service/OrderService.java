package com.petcare.order.service;

import com.petcare.branch.domain.StoreBranch;
import com.petcare.branch.repository.StoreBranchRepository;
import com.petcare.catalog.domain.InventoryMovement;
import com.petcare.catalog.domain.InventoryMovementReason;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.repository.InventoryMovementRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.domain.MembershipSourceType;
import com.petcare.common.domain.MembershipTier;
import com.petcare.common.domain.NameTagType;
import com.petcare.common.domain.NotificationType;
import com.petcare.common.domain.OrderChannel;
import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.PaymentMethod;
import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.common.dto.RefundBankInfoRequest;
import com.petcare.common.event.AdminRefundRequestedEvent;
import com.petcare.common.event.DeliveryFailedAlertEvent;
import com.petcare.common.event.OrderLocationEvent;
import com.petcare.common.event.OrderNotificationEvent;
import com.petcare.common.event.ShipperOrderReadyEvent;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.AddressSnapshot;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import com.petcare.common.port.PaymentPort;
import com.petcare.common.port.PaymentPort.PaymentSnapshot;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.order.domain.Cart;
import com.petcare.order.domain.CartItem;
import com.petcare.order.domain.Order;
import com.petcare.order.domain.OrderItem;
import com.petcare.order.dto.CheckoutRequest;
import com.petcare.order.dto.OrderDetailResponse;
import com.petcare.order.dto.OrderItemResponse;
import com.petcare.order.dto.OrderSummaryResponse;
import com.petcare.order.dto.PosCheckoutItemRequest;
import com.petcare.order.dto.PosCheckoutRequest;
import com.petcare.order.dto.ShipperDeliveryFailureRequest;
import com.petcare.order.dto.ShipperLocationRequest;
import com.petcare.order.dto.ShippingQuoteRequest;
import com.petcare.order.dto.ShippingQuoteResponse;
import com.petcare.order.dto.UpdateOrderStatusRequest;
import com.petcare.order.repository.CartItemRepository;
import com.petcare.order.repository.CartRepository;
import com.petcare.order.repository.OrderItemRepository;
import com.petcare.order.repository.OrderRepository;
import com.petcare.voucher.domain.VoucherScope;
import com.petcare.voucher.dto.VoucherClaimResult;
import com.petcare.voucher.service.VoucherService;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.security.SecureRandom;
import java.text.NumberFormat;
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
    private static final double MAX_FREE_SHIPPING_DISTANCE_KM = 15.0;
    private static final double BASE_DISTANCE_KM = 3.0;
    private static final long BASE_DISTANCE_SHIPPING_FEE = 15_000L;
    private static final long EXTRA_KM_SHIPPING_FEE = 5_000L;
    private static final double EARTH_RADIUS_KM = 6371.0;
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
            OrderStatus.PROCESSING, EnumSet.of(OrderStatus.READY_FOR_SHIPPING, OrderStatus.CANCELLED),
            OrderStatus.READY_FOR_SHIPPING, EnumSet.of(OrderStatus.SHIPPING, OrderStatus.CANCELLED),
            OrderStatus.SHIPPING, EnumSet.of(OrderStatus.COMPLETED),
            OrderStatus.DELIVERY_FAILED, EnumSet.of(OrderStatus.SHIPPING, OrderStatus.CANCELLED)
    );

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentPort paymentPort;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final IdentityPort identityPort;
    private final StoreBranchRepository storeBranchRepository;
    private final VoucherService voucherService;
    private final ApplicationEventPublisher eventPublisher;
    private final OsrmRoutingService osrmRoutingService;

    public OrderService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PaymentPort paymentPort,
            ProductVariantRepository productVariantRepository,
            InventoryMovementRepository inventoryMovementRepository,
            IdentityPort identityPort,
            StoreBranchRepository storeBranchRepository,
            VoucherService voucherService,
            ApplicationEventPublisher eventPublisher
    ) {
        this(
                cartRepository,
                cartItemRepository,
                orderRepository,
                orderItemRepository,
                paymentPort,
                productVariantRepository,
                inventoryMovementRepository,
                identityPort,
                storeBranchRepository,
                voucherService,
                eventPublisher,
                null
        );
    }

    @Autowired
    public OrderService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PaymentPort paymentPort,
            ProductVariantRepository productVariantRepository,
            InventoryMovementRepository inventoryMovementRepository,
            IdentityPort identityPort,
            StoreBranchRepository storeBranchRepository,
            VoucherService voucherService,
            ApplicationEventPublisher eventPublisher,
            OsrmRoutingService osrmRoutingService
    ) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentPort = paymentPort;
        this.productVariantRepository = productVariantRepository;
        this.inventoryMovementRepository = inventoryMovementRepository;
        this.identityPort = identityPort;
        this.storeBranchRepository = storeBranchRepository;
        this.voucherService = voucherService;
        this.eventPublisher = eventPublisher;
        this.osrmRoutingService = osrmRoutingService;
    }

    /**
     * Quotes nearest active branch distance and VND shipping fee before checkout.
     */
    @Transactional(readOnly = true)
    public ShippingQuoteResponse quoteShipping(Long userId, ShippingQuoteRequest request) {
        requireUserId(userId);
        Coordinates coords = resolveCoordinates(
                userId,
                request.addressId(),
                request.shippingLatitude(),
                request.shippingLongitude()
        );
        ShippingCalculationResult result = calculateShipping(coords.latitude(), coords.longitude(), request.subtotal());
        return result.toQuoteResponse();
    }

    /**
     * Checks out the customer's cart into a new order with server-calculated VND pricing and atomic stock deduction.
     */
    @Transactional
    public OrderDetailResponse checkout(Long userId, CheckoutRequest request) {
        requireUserId(userId);
        UserSnapshot customer = identityPort.findUserById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục"));

        ShippingSnapshot shipping = resolveShippingSnapshot(userId, request);

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.VALIDATION_ERROR, "Giỏ hàng đang trống"));
        Long cartId = cart.getId();

        List<CartItem> cartItems = cartItemRepository.findWithVariantAndProductByCartIdOrderByIdAsc(cartId);
        if (cartItems.isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Giỏ hàng đang trống");
        }

        List<CheckoutItemSnapshot> snapshots = new ArrayList<>(cartItems.size());
        long subtotal = 0L;
        for (CartItem cartItem : cartItems) {
            ProductVariant variant = cartItem.getVariant();
            Product product = variant.getProduct();
            if (product.getStatus() != ProductStatus.ACTIVE || product.getDeletedAt() != null) {
                throw new AppException(ErrorCode.OUT_OF_STOCK, "Sản phẩm không còn kinh doanh: " + product.getName());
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

        ShippingCalculationResult shippingCalc = calculateShipping(
                shipping.latitude(),
                shipping.longitude(),
                subtotal
        );
        long shippingFee = shippingCalc.shippingFee();

        // Claim vouchers before locking variants so lock ordering stays Voucher -> ProductVariant.
        String normalizedOrderVoucherCode = InputValidationSupport.normalizeOptionalText(request.voucherCode());
        String normalizedShippingVoucherCode = InputValidationSupport.normalizeOptionalText(request.shippingVoucherCode());
        if (normalizedOrderVoucherCode != null
                && normalizedShippingVoucherCode != null
                && normalizedOrderVoucherCode.equalsIgnoreCase(normalizedShippingVoucherCode)) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Không thể sử dụng cùng một mã cho cả giảm giá đơn hàng và giảm phí vận chuyển"
            );
        }

        Instant now = Instant.now();
        VoucherClaimResult orderVoucherClaim = null;
        if (normalizedOrderVoucherCode != null) {
            orderVoucherClaim = voucherService.claimVoucherForScope(
                    normalizedOrderVoucherCode,
                    VoucherScope.ORDER,
                    subtotal,
                    shippingFee,
                    now
            );
        }

        VoucherClaimResult shippingVoucherClaim = null;
        if (normalizedShippingVoucherCode != null) {
            shippingVoucherClaim = voucherService.claimVoucherForScope(
                    normalizedShippingVoucherCode,
                    VoucherScope.SHIPPING,
                    subtotal,
                    shippingFee,
                    now
            );
        }

        // Lock variants in ascending ID order to prevent cross-item transaction deadlocks.
        snapshots.sort(Comparator.comparing(CheckoutItemSnapshot::variantId));
        for (CheckoutItemSnapshot item : snapshots) {
            int updated = productVariantRepository.decrementStockIfAvailable(item.variantId(), item.quantity());
            if (updated == 0) {
                throw new AppException(ErrorCode.OUT_OF_STOCK, "Số lượng tồn kho không đủ cho phân loại: " + item.sku());
            }
        }

        MembershipTier customerTier = customer.membershipTier();
        long memberDiscount = MembershipTier.computeDiscountAmount(customerTier, subtotal);
        long voucherDiscount = orderVoucherClaim != null ? orderVoucherClaim.discountAmount() : 0L;
        long shippingDiscount = shippingVoucherClaim != null ? shippingVoucherClaim.discountAmount() : 0L;
        long effectiveShippingFee = Math.max(0L, shippingFee - shippingDiscount);

        NameTagType nameTagType = request.nameTagType() != null ? request.nameTagType() : NameTagType.NONE;
        String nameTagBossName = InputValidationSupport.normalizeOptionalText(request.nameTagBossName());
        String nameTagSenName = InputValidationSupport.normalizeOptionalText(request.nameTagSenName());
        if ((nameTagType == NameTagType.BOSS || nameTagType == NameTagType.BOTH) && nameTagBossName == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập tên Boss muốn làm thẻ tên");
        }
        if ((nameTagType == NameTagType.SEN || nameTagType == NameTagType.BOTH) && nameTagSenName == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập tên Sen muốn làm thẻ tên");
        }
        if (nameTagType == NameTagType.NONE) {
            nameTagBossName = null;
            nameTagSenName = null;
        } else if (nameTagType == NameTagType.BOSS) {
            nameTagSenName = null;
        } else if (nameTagType == NameTagType.SEN) {
            nameTagBossName = null;
        }
        long nameTagFee = nameTagType.feeVnd();

        long total = Math.addExact(
                Math.addExact(
                        Math.max(0L, subtotal - memberDiscount - voucherDiscount),
                        effectiveShippingFee
                ),
                nameTagFee
        );

        Order order = new Order();
        order.setCode(generateOrderCode());
        order.setUserId(userId);
        order.setStatus(request.paymentMethod() == PaymentMethod.COD
                ? OrderStatus.CONFIRMED
                : OrderStatus.PENDING_PAYMENT);
        order.setSubtotal(subtotal);
        order.setShippingFee(shippingFee);
        order.setShippingDiscount(shippingDiscount);
        order.setMemberDiscount(memberDiscount);
        order.setMemberTier(customerTier);
        order.setDiscount(voucherDiscount);
        order.setNameTagType(nameTagType);
        order.setNameTagBossName(nameTagBossName);
        order.setNameTagSenName(nameTagSenName);
        order.setNameTagFee(nameTagFee);
        order.setTotal(total);
        order.setReceiverName(shipping.receiverName());
        order.setReceiverPhone(shipping.receiverPhone());
        order.setShippingAddress(shipping.shippingAddress());
        order.setBranch(shippingCalc.branch());
        order.setShippingDistanceKm(shippingCalc.distanceKm());
        order.setShippingLat(shipping.latitude());
        order.setShippingLng(shipping.longitude());
        if (orderVoucherClaim != null) {
            order.setVoucher(orderVoucherClaim.voucher());
            order.setVoucherCode(orderVoucherClaim.voucher().getCode());
        }
        if (shippingVoucherClaim != null) {
            order.setShippingVoucher(shippingVoucherClaim.voucher());
            order.setShippingVoucherCode(shippingVoucherClaim.voucher().getCode());
        }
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
            movement.setCreatedByUserId(userId);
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
     * Creates an in-store counter (POS) order for walk-in customers with CASH or PAYOS (bank transfer).
     */
    @Transactional
    public OrderDetailResponse createPosOrder(Long staffUserId, PosCheckoutRequest request) {
        requireUserId(staffUserId);
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vui lòng chọn ít nhất một sản phẩm");
        }
        if (request.paymentMethod() != PaymentMethod.CASH && request.paymentMethod() != PaymentMethod.PAYOS) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Bán hàng tại quầy chỉ hỗ trợ thu tiền mặt (CASH) hoặc chuyển khoản (PAYOS)"
            );
        }

        Map<Long, Integer> mergedQtyByVariant = new java.util.LinkedHashMap<>();
        for (PosCheckoutItemRequest item : request.items()) {
            if (item == null || item.variantId() == null || item.quantity() <= 0) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Thông tin sản phẩm bán tại quầy không hợp lệ");
            }
            mergedQtyByVariant.merge(item.variantId(), item.quantity(), Integer::sum);
        }

        List<ProductVariant> variants = productVariantRepository.findWithProductByIdIn(mergedQtyByVariant.keySet());
        Map<Long, ProductVariant> variantMap = new HashMap<>(variants.size());
        for (ProductVariant variant : variants) {
            variantMap.put(variant.getId(), variant);
        }

        List<CheckoutItemSnapshot> snapshots = new ArrayList<>(mergedQtyByVariant.size());
        long subtotal = 0L;
        for (Map.Entry<Long, Integer> entry : mergedQtyByVariant.entrySet()) {
            ProductVariant variant = variantMap.get(entry.getKey());
            if (variant == null) {
                throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phân loại sản phẩm: #" + entry.getKey());
            }
            Product product = variant.getProduct();
            if (product.getStatus() != ProductStatus.ACTIVE || product.getDeletedAt() != null) {
                throw new AppException(ErrorCode.OUT_OF_STOCK, "Sản phẩm không còn kinh doanh: " + product.getName());
            }
            int quantity = entry.getValue();
            long unitPrice = variant.getPrice();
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

        VoucherClaimResult voucherClaim = null;
        if (InputValidationSupport.normalizeOptionalText(request.voucherCode()) != null) {
            voucherClaim = voucherService.claimVoucherForOrder(request.voucherCode(), subtotal, Instant.now());
        }

        snapshots.sort(Comparator.comparing(CheckoutItemSnapshot::variantId));
        for (CheckoutItemSnapshot item : snapshots) {
            int updated = productVariantRepository.decrementStockIfAvailable(item.variantId(), item.quantity());
            if (updated == 0) {
                throw new AppException(ErrorCode.OUT_OF_STOCK, "Số lượng tồn kho không đủ cho phân loại: " + item.sku());
            }
        }

        StoreBranch branch = resolvePosBranch(request.branchId());
        UserSnapshot linkedCustomer = null;
        if (request.customerId() != null) {
            linkedCustomer = identityPort.findUserById(request.customerId())
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản thành viên"));
            if (linkedCustomer.role() != UserRole.CUSTOMER || linkedCustomer.status() != UserStatus.ACTIVE) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Tài khoản được chọn không phải khách hàng đang hoạt động");
            }
        }

        MembershipTier memberTier = linkedCustomer != null ? linkedCustomer.membershipTier() : null;
        long memberDiscount = linkedCustomer != null
                ? MembershipTier.computeDiscountAmount(memberTier, subtotal)
                : 0L;
        long discount = voucherClaim != null ? voucherClaim.discountAmount() : 0L;
        long total = Math.max(0L, subtotal - memberDiscount - discount);
        boolean settleImmediately = request.paymentMethod() == PaymentMethod.CASH || total == 0L;

        String customerName = InputValidationSupport.normalizeOptionalText(request.customerName());
        if (customerName == null && linkedCustomer != null) {
            customerName = linkedCustomer.fullName();
        }
        String customerPhone = InputValidationSupport.normalizeOptionalText(request.customerPhone());
        if (customerPhone == null && linkedCustomer != null) {
            customerPhone = InputValidationSupport.normalizeOptionalText(linkedCustomer.phone());
        }
        String shippingAddress = branch != null
                ? "Mua tại quầy - " + branch.getName()
                : "Mua trực tiếp tại quầy Mochi Pet";

        Instant now = Instant.now();
        Order order = new Order();
        order.setCode(generateOrderCode());
        order.setUserId(linkedCustomer != null ? linkedCustomer.id() : staffUserId);
        order.setCreatedByStaffId(staffUserId);
        order.setOrderChannel(OrderChannel.POS);
        order.setStatus(settleImmediately ? OrderStatus.COMPLETED : OrderStatus.PENDING_PAYMENT);
        order.setSubtotal(subtotal);
        order.setShippingFee(0L);
        order.setMemberDiscount(memberDiscount);
        order.setMemberTier(memberTier);
        order.setDiscount(discount);
        order.setTotal(total);
        order.setReceiverName(customerName != null ? customerName : "Khách lẻ tại quầy");
        order.setReceiverPhone(customerPhone != null ? customerPhone : "Tại quầy");
        order.setShippingAddress(shippingAddress);
        order.setBranch(branch);
        if (voucherClaim != null) {
            order.setVoucher(voucherClaim.voucher());
            order.setVoucherCode(voucherClaim.voucher().getCode());
        }
        order.setPaymentMethod(request.paymentMethod());
        order.setPaymentStatus(settleImmediately ? OrderPaymentStatus.PAID : OrderPaymentStatus.PENDING);
        order.setNote(InputValidationSupport.normalizeOptionalText(request.note()));
        if (settleImmediately) {
            order.setDeliveredAt(now);
        }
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
            movement.setNote("POS Order " + savedOrder.getCode());
            movement.setCreatedByUserId(staffUserId);
            movements.add(movement);
        }

        List<OrderItem> savedItems = orderItemRepository.saveAllAndFlush(orderItems);
        inventoryMovementRepository.saveAllAndFlush(movements);

        PaymentSnapshot savedPayment = null;
        if (settleImmediately && total > 0) {
            savedPayment = paymentPort.recordOrderPayment(
                    savedOrder.getId(),
                    savedOrder.getCode(),
                    savedOrder.getUserId(),
                    PaymentType.ORDER_FULL,
                    request.paymentMethod() == PaymentMethod.CASH ? PaymentProvider.CASH : PaymentProvider.PAYOS,
                    generatePosCashTxnRef(savedOrder.getCode()),
                    total,
                    PaymentStatus.SUCCESS,
                    now
            );
        }

        if (settleImmediately) {
            recordOrderMembershipSpend(savedOrder);
        }

        List<OrderItemResponse> itemResponses = savedItems.stream()
                .map(OrderItemResponse::from)
                .toList();
        return OrderDetailResponse.from(savedOrder, itemResponses, savedPayment, false);
    }

    /**
     * Confirms a pending POS bank-transfer order at the counter and settles its payment as COMPLETED/PAID.
     */
    @Transactional
    public OrderDetailResponse confirmPosBankTransfer(String code, AuthPrincipal principal) {
        requireUserId(principal != null ? principal.userId() : null);
        Order order = orderRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (order.getOrderChannel() != OrderChannel.POS || order.getPaymentMethod() != PaymentMethod.PAYOS) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Chỉ có thể xác nhận chuyển khoản tại quầy cho đơn POS thanh toán chuyển khoản"
            );
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT || order.getPaymentStatus() != OrderPaymentStatus.PENDING) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Đơn hàng không ở trạng thái chờ thanh toán"
            );
        }

        Instant now = Instant.now();
        paymentPort.settlePendingPosPayment(
                order.getId(),
                order.getCode(),
                order.getUserId(),
                order.getTotal() != null ? order.getTotal() : 0L,
                generatePosCashTxnRef(order.getCode()),
                now
        );

        order.setStatus(OrderStatus.COMPLETED);
        order.setPaymentStatus(OrderPaymentStatus.PAID);
        order.setDeliveredAt(now);
        Order savedOrder = orderRepository.saveAndFlush(order);
        recordOrderMembershipSpend(savedOrder);
        return buildOrderDetailResponse(savedOrder);
    }

    /**
     * Cancels an unpaid PENDING_PAYMENT POS order and restores stock and claimed vouchers.
     */
    @Transactional
    public OrderDetailResponse cancelPosOrder(String code, AuthPrincipal principal) {
        requireUserId(principal != null ? principal.userId() : null);
        Order order = orderRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (order.getOrderChannel() != OrderChannel.POS || order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Chỉ có thể hủy đơn tại quầy đang ở trạng thái chờ thanh toán"
            );
        }

        return cancelOrderInternal(
                order,
                principal.userId(),
                "Hủy đơn chờ chuyển khoản tại quầy " + order.getCode(),
                null
        );
    }

    private StoreBranch resolvePosBranch(Long branchId) {
        if (branchId != null) {
            return storeBranchRepository.findById(branchId)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy chi nhánh cửa hàng"));
        }
        List<StoreBranch> activeBranches = storeBranchRepository.findByIsActiveTrueOrderByIsHeadquartersDescIdAsc();
        return activeBranches.isEmpty() ? null : activeBranches.get(0);
    }

    private static String generatePosCashTxnRef(String code) {
        byte[] randomBytes = new byte[4];
        SECURE_RANDOM.nextBytes(randomBytes);
        String suffix = java.util.HexFormat.of().withUpperCase().formatHex(randomBytes);
        String candidate = "POS-" + code.toUpperCase(Locale.ROOT) + "-" + suffix;
        return candidate.length() <= 64 ? candidate : candidate.substring(0, 64);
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
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));
        return buildOrderDetailResponse(order);
    }

    /**
     * Cancels a customer's own order when in PENDING_PAYMENT, CONFIRMED, or PROCESSING,
     * restoring stock and updating any associated payments.
     */
    @Transactional
    public OrderDetailResponse cancelCustomerOrder(Long userId, String code) {
        return cancelCustomerOrder(userId, code, null);
    }

    /**
     * Cancels a customer's own order when in PENDING_PAYMENT, CONFIRMED, or PROCESSING,
     * restoring stock, updating any associated payments, and optionally recording refund bank details.
     */
    @Transactional
    public OrderDetailResponse cancelCustomerOrder(
            Long userId,
            String code,
            RefundBankInfoRequest refundBankInfo
    ) {
        requireUserId(userId);
        Order order = orderRepository.findByCodeAndUserIdForUpdate(normalizeCode(code), userId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (!isCustomerCancellable(order.getStatus())) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Không thể hủy đơn hàng ở trạng thái: " + order.getStatus()
            );
        }

        return cancelOrderInternal(
                order,
                userId,
                "Customer cancelled order " + order.getCode(),
                refundBankInfo
        );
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
                predicates.add(buildOrderSearchPredicate(root, cb, normalizedQuery, false));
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
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));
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
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));

        OrderStatus currentStatus = order.getStatus();
        OrderStatus targetStatus = request.status();
        Set<OrderStatus> allowedTargets = ADMIN_ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of());
        if (!allowedTargets.contains(targetStatus)) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Không thể chuyển trạng thái đơn hàng từ " + currentStatus + " sang " + targetStatus
            );
        }

        if ((targetStatus == OrderStatus.SHIPPING || targetStatus == OrderStatus.COMPLETED)
                && principal != null
                && principal.role() != UserRole.ADMIN) {
            throw new AppException(
                    ErrorCode.FORBIDDEN,
                    "Chỉ nhân viên giao hàng (SHIPPER) hoặc quản trị viên mới được cập nhật trạng thái giao hàng"
            );
        }

        Long actorId = principal != null ? principal.userId() : null;

        if (targetStatus == OrderStatus.CANCELLED) {
            return cancelOrderInternal(order, actorId, "Staff cancelled order " + order.getCode(), null);
        }

        Instant now = Instant.now();
        order.setStatus(targetStatus);
        if (targetStatus == OrderStatus.SHIPPING
                && (currentStatus == OrderStatus.DELIVERY_FAILED || order.getShipperAssignedAt() == null)) {
            order.setShipperAssignedAt(now);
        }
        if (targetStatus == OrderStatus.COMPLETED) {
            if (order.getDeliveredAt() == null) {
                order.setDeliveredAt(now);
            }
            settleCodOnCompletion(order, now);
        }

        Order savedOrder = orderRepository.saveAndFlush(order);
        if (targetStatus == OrderStatus.COMPLETED) {
            recordOrderMembershipSpend(savedOrder);
        }
        publishAdminOrderStatusNotification(savedOrder, targetStatus);
        return buildOrderDetailResponse(savedOrder);
    }

    /**
     * Lists paginated orders for shippers either in AVAILABLE (unassigned READY_FOR_SHIPPING)
     * or MINE (assigned to the authenticated shipper) scope.
     */
    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> listShipperOrders(
            AuthPrincipal principal,
            String scope,
            OrderStatus status,
            String query,
            int page,
            int size
    ) {
        requireUserId(principal != null ? principal.userId() : null);
        String normalizedScope = scope == null ? "AVAILABLE" : scope.trim().toUpperCase(Locale.ROOT);
        boolean isAvailableScope;
        if ("AVAILABLE".equals(normalizedScope)) {
            isAvailableScope = true;
        } else if ("MINE".equals(normalizedScope)) {
            isAvailableScope = false;
        } else {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Phạm vi lọc đơn giao hàng phải là AVAILABLE hoặc MINE"
            );
        }

        Sort sort = isAvailableScope
                ? Sort.by(Sort.Direction.ASC, "createdAt", "id")
                : Sort.by(Sort.Direction.DESC, "createdAt", "id");
        Pageable pageable = buildSortedPageable(page, size, sort);
        String normalizedQuery = InputValidationSupport.normalizeOptionalText(query);

        Specification<Order> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (isAvailableScope) {
                predicates.add(cb.equal(root.get("status"), OrderStatus.READY_FOR_SHIPPING));
                predicates.add(cb.isNull(root.get("shipperId")));
            } else {
                predicates.add(cb.equal(root.get("shipperId"), principal.userId()));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (normalizedQuery != null) {
                predicates.add(buildOrderSearchPredicate(root, cb, normalizedQuery, true));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return toOrderSummaryPage(orderRepository.findAll(spec, pageable));
    }

    /**
     * Retrieves order details for a shipper if the order is available to claim, assigned to them, or requested by ADMIN.
     */
    @Transactional(readOnly = true)
    public OrderDetailResponse getShipperOrder(String code, AuthPrincipal principal) {
        requireUserId(principal != null ? principal.userId() : null);
        Order order = orderRepository.findByCode(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));

        boolean isAvailable = order.getStatus() == OrderStatus.READY_FOR_SHIPPING && order.getShipperId() == null;
        if (!isAvailable) {
            verifyShipperOwnershipOrAdmin(order, principal, "Bạn không có quyền xem đơn hàng này");
        }

        return buildOrderDetailResponse(order);
    }

    /**
     * Claims an unassigned READY_FOR_SHIPPING order under pessimistic row lock and advances it to SHIPPING.
     */
    @Transactional
    public OrderDetailResponse acceptOrderForShipping(String code, AuthPrincipal principal) {
        requireUserId(principal != null ? principal.userId() : null);
        Order order = orderRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (order.getStatus() != OrderStatus.READY_FOR_SHIPPING || order.getShipperId() != null) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Đơn hàng chưa sẵn sàng giao hoặc đã có nhân viên giao hàng khác tiếp nhận"
            );
        }

        UserSnapshot shipper = identityPort.findUserById(principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản shipper"));

        order.setShipperId(shipper.id());
        order.setShipperName(shipper.fullName());
        order.setShipperPhone(shipper.phone());
        order.setShipperAssignedAt(Instant.now());
        order.setStatus(OrderStatus.SHIPPING);

        Order saved = orderRepository.saveAndFlush(order);
        String shipperInfo = formatShipperInfo(shipper.fullName(), shipper.phone());
        publishOrderNotification(
                saved,
                "Đơn hàng đang giao",
                "Shipper " + shipperInfo + " đã tiếp nhận và đang giao đơn hàng "
                        + saved.getCode() + " tới bạn."
        );
        return buildOrderDetailResponse(saved);
    }

    /**
     * Completes a SHIPPING order assigned to the authenticated shipper (or any order for ADMIN) and settles COD payment.
     */
    @Transactional
    public OrderDetailResponse completeShippedOrder(String code, AuthPrincipal principal) {
        requireUserId(principal != null ? principal.userId() : null);
        Order order = orderRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (order.getStatus() != OrderStatus.SHIPPING) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Chỉ có thể hoàn thành đơn hàng đang ở trạng thái SHIPPING"
            );
        }

        verifyShipperOwnershipOrAdmin(
                order,
                principal,
                "Bạn không có quyền hoàn thành đơn hàng của nhân viên giao hàng khác"
        );

        Instant now = Instant.now();
        order.setStatus(OrderStatus.COMPLETED);
        order.setDeliveredAt(now);
        settleCodOnCompletion(order, now);

        Order saved = orderRepository.saveAndFlush(order);
        recordOrderMembershipSpend(saved);
        publishOrderNotification(
                saved,
                "Đơn hàng hoàn tất",
                "Đơn hàng " + saved.getCode() + " đã giao thành công. Cảm ơn bạn đã mua sắm tại Mochi Pet!"
        );
        return buildOrderDetailResponse(saved);
    }

    /**
     * Records qualified lifetime spend for a COMPLETED and PAID order (Online or POS).
     */
    @Transactional
    public void recordOrderMembershipSpend(Order order) {
        if (order == null
                || order.getStatus() != OrderStatus.COMPLETED
                || order.getPaymentStatus() != OrderPaymentStatus.PAID
                || order.getUserId() == null) {
            return;
        }
        long effectiveShippingFee = Math.max(0L, order.getShippingFee() - order.getShippingDiscount());
        long qualifiedAmount = Math.max(0L, order.getTotal() - effectiveShippingFee);
        if (qualifiedAmount <= 0L) {
            return;
        }
        MembershipSourceType sourceType = order.getOrderChannel() == OrderChannel.POS
                ? MembershipSourceType.ORDER_POS
                : MembershipSourceType.ORDER_ONLINE;
        identityPort.recordMembershipSpend(
                order.getUserId(),
                sourceType,
                order.getId(),
                order.getCode(),
                qualifiedAmount
        );
    }

    /**
     * Marks a SHIPPING order as DELIVERY_FAILED, increments delivery attempts, and notifies customer, admin, and sales.
     */
    @Transactional
    public OrderDetailResponse failShippedOrder(
            String code,
            ShipperDeliveryFailureRequest request,
            AuthPrincipal principal
    ) {
        requireUserId(principal != null ? principal.userId() : null);
        Order order = orderRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (order.getStatus() != OrderStatus.SHIPPING) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Chỉ có thể báo giao thất bại cho đơn hàng đang ở trạng thái SHIPPING"
            );
        }

        verifyShipperOwnershipOrAdmin(
                order,
                principal,
                "Bạn không có quyền báo giao thất bại cho đơn hàng của nhân viên giao hàng khác"
        );

        String trimmedReason = request.reason().trim();
        order.setStatus(OrderStatus.DELIVERY_FAILED);
        order.setDeliveryFailureReason(trimmedReason);
        order.setDeliveryFailedAt(Instant.now());
        order.setDeliveryAttemptCount(
                (order.getDeliveryAttemptCount() != null ? order.getDeliveryAttemptCount() : 0) + 1
        );

        Order saved = orderRepository.saveAndFlush(order);
        publishOrderNotification(
                saved,
                "Giao hàng chưa thành công",
                "Đơn hàng " + saved.getCode() + " giao chưa thành công (Lý do: "
                        + saved.getDeliveryFailureReason()
                        + "). Nhân viên sẽ liên hệ giao lại hoặc hỗ trợ hủy đơn."
        );
        eventPublisher.publishEvent(new DeliveryFailedAlertEvent(saved.getCode(), saved.getDeliveryFailureReason()));
        return buildOrderDetailResponse(saved);
    }

    /**
     * Resumes delivery for a DELIVERY_FAILED order by transitioning it back to SHIPPING and notifying the customer.
     */
    @Transactional
    public OrderDetailResponse redeliverOrder(String code, AuthPrincipal principal) {
        requireUserId(principal != null ? principal.userId() : null);
        Order order = orderRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (order.getStatus() != OrderStatus.DELIVERY_FAILED) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Chỉ có thể giao lại đơn hàng đang ở trạng thái DELIVERY_FAILED"
            );
        }

        verifyShipperOwnershipOrAdmin(
                order,
                principal,
                "Bạn không có quyền giao lại đơn hàng của nhân viên giao hàng khác"
        );

        order.setStatus(OrderStatus.SHIPPING);
        order.setShipperAssignedAt(Instant.now());

        Order saved = orderRepository.saveAndFlush(order);
        String shipperInfo;
        if (saved.getShipperName() != null) {
            shipperInfo = formatShipperInfo(saved.getShipperName(), saved.getShipperPhone());
        } else {
            UserSnapshot fallbackShipper = identityPort.findUserById(principal.userId()).orElse(null);
            shipperInfo = fallbackShipper != null
                    ? formatShipperInfo(fallbackShipper.fullName(), fallbackShipper.phone())
                    : "Mochi Pet";
        }
        publishOrderNotification(
                saved,
                "Đơn hàng đang được giao lại",
                "Shipper " + shipperInfo + " đang giao lại đơn hàng " + saved.getCode() + " tới bạn."
        );
        return buildOrderDetailResponse(saved);
    }

    /**
     * Updates live GPS coordinates for an in-flight SHIPPING order and emits an AFTER_COMMIT tracking event.
     */
    @Transactional
    public OrderDetailResponse updateShipperLocation(
            String code,
            ShipperLocationRequest request,
            AuthPrincipal principal
    ) {
        requireUserId(principal != null ? principal.userId() : null);
        Double latitude = InputValidationSupport.validateOptionalLatitude(request.latitude());
        Double longitude = InputValidationSupport.validateOptionalLongitude(request.longitude());

        Order order = orderRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (order.getStatus() != OrderStatus.SHIPPING) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Chỉ có thể cập nhật vị trí cho đơn hàng đang ở trạng thái SHIPPING"
            );
        }

        verifyShipperOwnershipOrAdmin(
                order,
                principal,
                "Bạn không có quyền cập nhật vị trí cho đơn hàng của nhân viên giao hàng khác"
        );

        Instant now = Instant.now();
        String currentRoad = InputValidationSupport.normalizeOptionalText(request.currentRoad());
        order.setShipperLat(latitude);
        order.setShipperLng(longitude);
        order.setShipperCurrentRoad(currentRoad);
        order.setShipperLocationUpdatedAt(now);

        Order saved = orderRepository.saveAndFlush(order);
        eventPublisher.publishEvent(new OrderLocationEvent(
                saved.getUserId(),
                saved.getCode(),
                saved.getShipperLat(),
                saved.getShipperLng(),
                saved.getShipperCurrentRoad(),
                saved.getShipperLocationUpdatedAt()
        ));
        return buildOrderDetailResponse(saved);
    }

    /**
     * Releases any voucher usage claimed by an order that is being cancelled or expired.
     */
    @Transactional
    public void releaseVoucherForOrder(Order order) {
        if (order == null) {
            return;
        }
        if (order.getVoucher() != null) {
            voucherService.releaseVoucherFromOrder(order.getVoucher());
        }
        if (order.getShippingVoucher() != null) {
            voucherService.releaseVoucherFromOrder(order.getShippingVoucher());
        }
    }

    /**
     * Restores inventory stock for all items in an order and records immutable CANCEL ledger entries.
     * Reused by cancellation, overdue PayOS expiration, and failed PayOS webhook/return callbacks.
     */
    @Transactional
    public void restoreStockForOrder(Order order, Long actorId, String note) {
        Long orderId = order.getId();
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

        String normalizedNote = InputValidationSupport.normalizeOptionalText(note);
        List<InventoryMovement> movements = new ArrayList<>(variantQuantities.size());
        for (VariantQty vq : variantQuantities) {
            InventoryMovement movement = new InventoryMovement();
            movement.setVariant(productVariantRepository.getReferenceById(vq.variantId()));
            movement.setDelta(vq.quantity());
            movement.setReason(InventoryMovementReason.CANCEL);
            movement.setRefId(orderId);
            movement.setNote(normalizedNote);
            movement.setCreatedByUserId(actorId);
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
            releaseVoucherForOrder(savedOrder);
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

    private OrderDetailResponse cancelOrderInternal(
            Order order,
            Long actorId,
            String note,
            RefundBankInfoRequest refundBankInfo
    ) {
        Long orderId = order.getId();
        OrderPaymentStatus currentPaymentStatus = order.getPaymentStatus();
        boolean hasRefundPendingPayment = false;

        if (currentPaymentStatus == OrderPaymentStatus.PAID) {
            hasRefundPendingPayment = paymentPort.transitionOrderPaymentsToRefundPending(
                    orderId,
                    refundBankInfo,
                    Instant.now()
            );
        } else if (currentPaymentStatus == OrderPaymentStatus.PENDING) {
            markPendingPaymentsFailed(orderId);
            order.setPaymentStatus(OrderPaymentStatus.FAILED);
        }

        order.setStatus(OrderStatus.CANCELLED);
        // Flush Order and Payment before restoreStockForOrder invokes clearAutomatically=true bulk stock update.
        Order savedOrder = orderRepository.saveAndFlush(order);

        releaseVoucherForOrder(savedOrder);
        restoreStockForOrder(savedOrder, actorId, note);
        String cancelContent = currentPaymentStatus == OrderPaymentStatus.PAID
                ? "Đơn hàng " + savedOrder.getCode() + " đã được hủy và đang chờ hoàn tiền."
                : "Đơn hàng " + savedOrder.getCode() + " đã được hủy.";
        publishOrderNotification(savedOrder, "Đơn hàng đã bị hủy", cancelContent);
        if (hasRefundPendingPayment) {
            String bankSuffix = refundBankInfo != null
                    ? " Khách đã gửi tài khoản nhận hoàn tiền để quét VietQR."
                    : " Đang chờ khách cung cấp tài khoản nhận hoàn tiền.";
            String formattedAmount = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
                    .format(savedOrder.getTotal()) + " đ";
            eventPublisher.publishEvent(new AdminRefundRequestedEvent(
                    NotificationType.ORDER,
                    "Yêu cầu hoàn tiền đơn hàng",
                    "Đơn hàng " + savedOrder.getCode() + " đã hủy sau thanh toán, cần hoàn "
                            + formattedAmount + "." + bankSuffix,
                    "/admin/orders?code=" + savedOrder.getCode()
            ));
        }
        // restoreStockForOrder invokes clearAutomatically=true bulk stock update, detaching savedOrder.
        Order refreshedOrder = orderRepository.findById(savedOrder.getId()).orElse(savedOrder);
        return buildOrderDetailResponse(refreshedOrder);
    }

    private void settleCodOnCompletion(Order order, Instant now) {
        if (order.getPaymentMethod() == PaymentMethod.COD
                && order.getPaymentStatus() != OrderPaymentStatus.PAID) {
            order.setPaymentStatus(OrderPaymentStatus.PAID);

            paymentPort.recordOrderPayment(
                    order.getId(),
                    order.getCode(),
                    order.getUserId(),
                    PaymentType.ORDER_FULL,
                    PaymentProvider.COD,
                    "COD-" + order.getCode(),
                    order.getTotal(),
                    PaymentStatus.SUCCESS,
                    now
            );
        }
    }

    private void publishAdminOrderStatusNotification(Order order, OrderStatus targetStatus) {
        switch (targetStatus) {
            case PROCESSING -> publishOrderNotification(
                    order,
                    "Đơn hàng đang được xử lý",
                    "Đơn hàng " + order.getCode() + " đang được chuẩn bị tại Mochi Pet."
            );
            case READY_FOR_SHIPPING -> {
                publishOrderNotification(
                        order,
                        "Đơn hàng đã đóng gói xong",
                        "Đơn hàng " + order.getCode() + " đã chuẩn bị xong và đang chờ shipper nhận giao."
                );
                eventPublisher.publishEvent(new ShipperOrderReadyEvent(
                        order.getCode(),
                        "Có đơn hàng mới chờ giao",
                        "Đơn hàng " + order.getCode() + " đã sẵn sàng để nhận giao tới " + order.getShippingAddress() + ".",
                        "/shipper/orders?code=" + order.getCode()
                ));
            }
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
                order.getUserId(),
                title,
                content,
                "/orders/" + order.getCode()
        ));
    }

    private void markPendingPaymentsFailed(Long orderId) {
        paymentPort.markPendingOrderPaymentsFailed(orderId);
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

        Set<Long> refundPendingOrderIds = new java.util.HashSet<>();
        Map<Long, List<PaymentSnapshot>> paymentsByOrder = paymentPort.findByOrderIds(orderIds);
        for (Map.Entry<Long, List<PaymentSnapshot>> entry : paymentsByOrder.entrySet()) {
            boolean hasRefundPending = entry.getValue().stream()
                    .anyMatch(p -> p.status() == PaymentStatus.REFUND_PENDING);
            if (hasRefundPending) {
                refundPendingOrderIds.add(entry.getKey());
            }
        }

        return orderPage.map(order -> OrderSummaryResponse.from(
                order,
                itemCountByOrderId.getOrDefault(order.getId(), 0),
                refundPendingOrderIds.contains(order.getId())
        ));
    }

    private OrderDetailResponse buildOrderDetailResponse(Order order) {
        List<OrderItemResponse> itemResponses = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
                .map(OrderItemResponse::from)
                .toList();
        PaymentSnapshot latestPayment = paymentPort.findByOrderId(order.getId()).stream()
                .max(Comparator.comparing(PaymentSnapshot::createdAt).thenComparing(PaymentSnapshot::id))
                .orElse(null);
        return OrderDetailResponse.from(
                order,
                itemResponses,
                latestPayment,
                isCustomerCancellable(order.getStatus())
        );
    }

    private ShippingSnapshot resolveShippingSnapshot(Long userId, CheckoutRequest request) {
        Double explicitLat = InputValidationSupport.validateOptionalLatitude(request.shippingLatitude());
        Double explicitLng = InputValidationSupport.validateOptionalLongitude(request.shippingLongitude());

        if (request.addressId() != null) {
            AddressSnapshot address = identityPort.findAddressByIdAndUserId(request.addressId(), userId)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy địa chỉ giao hàng"));
            String fullAddress = String.join(
                    ", ",
                    address.street().trim(),
                    address.ward().trim(),
                    address.district().trim(),
                    address.province().trim()
            );
            Coordinates coords = selectCoordinates(
                    explicitLat,
                    explicitLng,
                    address.latitude(),
                    address.longitude()
            );
            return new ShippingSnapshot(
                    address.receiverName().trim(),
                    address.phone().trim(),
                    fullAddress,
                    coords.latitude(),
                    coords.longitude()
            );
        }

        String receiverName = InputValidationSupport.normalizeOptionalText(request.receiverName());
        String receiverPhone = InputValidationSupport.normalizeOptionalText(request.receiverPhone());
        String shippingAddress = InputValidationSupport.normalizeOptionalText(request.shippingAddress());
        if (receiverName == null || receiverPhone == null || shippingAddress == null) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Vui lòng nhập đầy đủ tên người nhận, số điện thoại và địa chỉ giao hàng"
            );
        }
        Coordinates coords = selectCoordinates(explicitLat, explicitLng, null, null);
        return new ShippingSnapshot(receiverName, receiverPhone, shippingAddress, coords.latitude(), coords.longitude());
    }

    private Coordinates resolveCoordinates(
            Long userId,
            Long addressId,
            Double rawShippingLatitude,
            Double rawShippingLongitude
    ) {
        Double explicitLat = InputValidationSupport.validateOptionalLatitude(rawShippingLatitude);
        Double explicitLng = InputValidationSupport.validateOptionalLongitude(rawShippingLongitude);
        if (explicitLat != null && explicitLng != null) {
            return new Coordinates(explicitLat, explicitLng);
        }
        if (addressId != null) {
            AddressSnapshot address = identityPort.findAddressByIdAndUserId(addressId, userId)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy địa chỉ giao hàng"));
            return selectCoordinates(null, null, address.latitude(), address.longitude());
        }
        return new Coordinates(null, null);
    }

    private static Coordinates selectCoordinates(
            Double explicitLat,
            Double explicitLng,
            Double fallbackLat,
            Double fallbackLng
    ) {
        if (explicitLat != null && explicitLng != null) {
            return new Coordinates(explicitLat, explicitLng);
        }
        if (fallbackLat != null && fallbackLng != null) {
            return new Coordinates(fallbackLat, fallbackLng);
        }
        return new Coordinates(null, null);
    }

    private ShippingCalculationResult calculateShipping(Double latitude, Double longitude, long subtotal) {
        StoreBranch nearestBranch = null;
        Double distanceKm = null;

        if (latitude != null && longitude != null) {
            List<StoreBranch> activeBranches = storeBranchRepository.findByIsActiveTrueOrderByIsHeadquartersDescIdAsc();
            double minDistance = Double.POSITIVE_INFINITY;
            for (StoreBranch branch : activeBranches) {
                double candidateKm = haversineKm(latitude, longitude, branch.getLatitude(), branch.getLongitude());
                if (candidateKm < minDistance) {
                    minDistance = candidateKm;
                    nearestBranch = branch;
                }
            }
            if (nearestBranch != null) {
                double haversineRounded = Math.round(minDistance * 100.0) / 100.0;
                distanceKm = osrmRoutingService != null
                        ? osrmRoutingService.getDrivingDistanceKm(
                                nearestBranch.getLatitude(),
                                nearestBranch.getLongitude(),
                                latitude,
                                longitude
                        ).orElse(haversineRounded)
                        : haversineRounded;
            }
        }

        long shippingFee;
        if (nearestBranch != null && distanceKm != null) {
            if (subtotal >= FREE_SHIPPING_THRESHOLD && distanceKm <= MAX_FREE_SHIPPING_DISTANCE_KM) {
                shippingFee = 0L;
            } else if (distanceKm <= BASE_DISTANCE_KM) {
                shippingFee = BASE_DISTANCE_SHIPPING_FEE;
            } else {
                shippingFee = BASE_DISTANCE_SHIPPING_FEE
                        + ((long) Math.ceil(distanceKm) - 3L) * EXTRA_KM_SHIPPING_FEE;
            }
        } else {
            shippingFee = subtotal >= FREE_SHIPPING_THRESHOLD ? 0L : STANDARD_SHIPPING_FEE;
        }

        return new ShippingCalculationResult(nearestBranch, distanceKm, shippingFee, shippingFee == 0L);
    }

    private static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2.0)
                * Math.sin(dLng / 2.0);
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
        return EARTH_RADIUS_KM * c;
    }

    private static void verifyShipperOwnershipOrAdmin(
            Order order,
            AuthPrincipal principal,
            String forbiddenMessage
    ) {
        boolean isAdmin = principal.role() == UserRole.ADMIN;
        boolean isAssignedShipper = order.getShipperId() != null
                && order.getShipperId().equals(principal.userId());
        if (!isAdmin && !isAssignedShipper) {
            throw new AppException(ErrorCode.FORBIDDEN, forbiddenMessage);
        }
    }

    private static String formatShipperInfo(String fullName, String phone) {
        if (fullName == null || fullName.isBlank()) {
            return "Mochi Pet";
        }
        return (phone != null && !phone.isBlank())
                ? fullName + " (SĐT: " + phone.trim() + ")"
                : fullName;
    }

    private static boolean isCustomerCancellable(OrderStatus status) {
        return CUSTOMER_CANCELLABLE_STATUSES.contains(status);
    }

    private static void requireUserId(Long userId) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục");
        }
    }

    private static String normalizeCode(String code) {
        String normalized = InputValidationSupport.normalizeOptionalText(code);
        if (normalized == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn hàng");
        }
        return normalized;
    }

    private static Pageable buildPageable(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return PageRequest.of(safePage, safeSize);
    }

    private static Pageable buildSortedPageable(int page, int size) {
        return buildSortedPageable(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))
        );
    }

    private static Pageable buildSortedPageable(int page, int size, Sort sort) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return PageRequest.of(safePage, safeSize, sort);
    }

    private static Predicate buildOrderSearchPredicate(
            Root<Order> root,
            CriteriaBuilder cb,
            String normalizedQuery,
            boolean includeShippingAddress
    ) {
        String pattern = "%" + escapeLike(normalizedQuery.toLowerCase(Locale.ROOT)) + "%";
        List<Predicate> fields = new ArrayList<>();
        fields.add(cb.like(cb.lower(root.get("code")), pattern, '!'));
        fields.add(cb.like(cb.lower(root.get("receiverName")), pattern, '!'));
        fields.add(cb.like(cb.lower(root.get("receiverPhone")), pattern, '!'));
        if (includeShippingAddress) {
            fields.add(cb.like(cb.lower(root.get("shippingAddress")), pattern, '!'));
        }
        return cb.or(fields.toArray(Predicate[]::new));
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

    private record ShippingSnapshot(
            String receiverName,
            String receiverPhone,
            String shippingAddress,
            Double latitude,
            Double longitude
    ) {
    }

    private record Coordinates(Double latitude, Double longitude) {
    }

    private record ShippingCalculationResult(
            StoreBranch branch,
            Double distanceKm,
            long shippingFee,
            boolean freeShippingApplied
    ) {
        private ShippingQuoteResponse toQuoteResponse() {
            return new ShippingQuoteResponse(
                    branch != null ? branch.getId() : null,
                    branch != null ? branch.getName() : null,
                    branch != null ? branch.getAddress() : null,
                    branch != null ? branch.getLatitude() : null,
                    branch != null ? branch.getLongitude() : null,
                    distanceKm,
                    shippingFee,
                    freeShippingApplied
            );
        }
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
