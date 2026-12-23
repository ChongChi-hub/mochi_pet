package com.petcare.order.service;

import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductImage;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.repository.ProductImageRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.order.domain.Cart;
import com.petcare.order.domain.CartItem;
import com.petcare.order.dto.AddCartItemRequest;
import com.petcare.order.dto.CartItemResponse;
import com.petcare.order.dto.CartResponse;
import com.petcare.order.dto.UpdateCartItemRequest;
import com.petcare.order.repository.CartItemRepository;
import com.petcare.order.repository.CartRepository;
import com.petcare.user.domain.User;
import com.petcare.user.repository.UserRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for customer shopping cart retrieval, item mutations, stock validation, and cleanup.
 */
@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductImageRepository productImageRepository;
    private final UserRepository userRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductVariantRepository productVariantRepository,
            ProductImageRepository productImageRepository,
            UserRepository userRepository
    ) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productVariantRepository = productVariantRepository;
        this.productImageRepository = productImageRepository;
        this.userRepository = userRepository;
    }

    /**
     * Returns the customer's current cart without creating a database row if no cart exists yet.
     */
    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        requireUserId(userId);
        return cartRepository.findByUserId(userId)
                .map(cart -> buildCartResponse(cart.getId()))
                .orElseGet(CartService::emptyCartResponse);
    }

    /**
     * Adds a variant quantity to the customer's cart, accumulating existing quantities and checking stock.
     */
    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        requireUserId(userId);
        ProductVariant variant = productVariantRepository.findById(request.variantId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phân loại sản phẩm"));
        requireActiveProduct(variant);

        Cart cart = getOrCreateCart(userId);
        CartItem item = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variant.getId())
                .orElse(null);

        int existingQty = item != null ? item.getQuantity() : 0;
        long requestedTotal = (long) existingQty + request.quantity();
        ensureStockAvailable(variant, requestedTotal);

        if (item == null) {
            item = new CartItem();
            item.setCart(cart);
            item.setVariant(variant);
        }
        item.setQuantity((int) requestedTotal);
        cartItemRepository.saveAndFlush(item);

        return buildCartResponse(cart.getId());
    }

    /**
     * Updates a specific cart item's quantity, or removes it when {@code quantity == 0}.
     */
    @Transactional
    public CartResponse updateItem(Long userId, Long itemId, UpdateCartItemRequest request) {
        requireUserId(userId);
        CartItem item = requireOwnedCartItem(itemId, userId);
        Long cartId = item.getCart().getId();

        if (request.quantity() == 0) {
            cartItemRepository.delete(item);
            cartItemRepository.flush();
            return buildCartResponse(cartId);
        }

        ProductVariant variant = item.getVariant();
        requireActiveProduct(variant);
        ensureStockAvailable(variant, request.quantity());

        item.setQuantity(request.quantity());
        cartItemRepository.saveAndFlush(item);
        return buildCartResponse(cartId);
    }

    /**
     * Removes a single item owned by the customer from their cart.
     */
    @Transactional
    public CartResponse removeItem(Long userId, Long itemId) {
        requireUserId(userId);
        CartItem item = requireOwnedCartItem(itemId, userId);
        Long cartId = item.getCart().getId();

        cartItemRepository.delete(item);
        cartItemRepository.flush();
        return buildCartResponse(cartId);
    }

    /**
     * Deletes all items from the customer's cart if a cart exists.
     */
    @Transactional
    public CartResponse clearCart(Long userId) {
        requireUserId(userId);
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cartItemRepository.deleteByCartId(cart.getId());
            cartItemRepository.flush();
        });
        return emptyCartResponse();
    }

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục"));
                    Cart cart = new Cart();
                    cart.setUser(user);
                    return cartRepository.saveAndFlush(cart);
                });
    }

    private CartItem requireOwnedCartItem(Long itemId, Long userId) {
        return cartItemRepository.findByIdAndCartUserId(itemId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy sản phẩm trong giỏ hàng"));
    }

    private CartResponse buildCartResponse(Long cartId) {
        List<CartItem> items = cartItemRepository.findWithVariantAndProductByCartIdOrderByIdAsc(cartId);
        if (items.isEmpty()) {
            return emptyCartResponse();
        }

        Set<Long> productIds = items.stream()
                .map(item -> item.getVariant().getProduct().getId())
                .collect(Collectors.toSet());

        Map<Long, String> firstImageByProductId = new LinkedHashMap<>();
        for (ProductImage image : productImageRepository.findByProductIdInOrderBySortOrderAscIdAsc(productIds)) {
            firstImageByProductId.putIfAbsent(image.getProduct().getId(), image.getUrl());
        }

        List<CartItemResponse> responseItems = items.stream()
                .map(item -> toItemResponse(item, firstImageByProductId))
                .toList();

        int totalQuantity = responseItems.stream()
                .mapToInt(CartItemResponse::quantity)
                .sum();
        long subtotal = responseItems.stream()
                .mapToLong(CartItemResponse::lineTotal)
                .sum();

        return new CartResponse(responseItems, totalQuantity, subtotal);
    }

    private CartItemResponse toItemResponse(CartItem item, Map<Long, String> firstImageByProductId) {
        ProductVariant variant = item.getVariant();
        Product product = variant.getProduct();
        int quantity = item.getQuantity();
        long unitPrice = variant.getPrice();
        long lineTotal = Math.multiplyExact(unitPrice, (long) quantity);
        int stockQty = variant.getStockQty();
        boolean available = isProductActive(product) && stockQty >= quantity;

        return new CartItemResponse(
                item.getId(),
                variant.getId(),
                product.getId(),
                product.getName(),
                product.getSlug(),
                variant.getName(),
                variant.getSku(),
                unitPrice,
                quantity,
                stockQty,
                lineTotal,
                firstImageByProductId.get(product.getId()),
                available
        );
    }

    private static void requireUserId(Long userId) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục");
        }
    }

    private static void requireActiveProduct(ProductVariant variant) {
        if (!isProductActive(variant.getProduct())) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy sản phẩm");
        }
    }

    private static boolean isProductActive(Product product) {
        return product.getStatus() == ProductStatus.ACTIVE && product.getDeletedAt() == null;
    }

    private static void ensureStockAvailable(ProductVariant variant, long requestedQty) {
        if (requestedQty > variant.getStockQty()) {
            throw new AppException(
                    ErrorCode.OUT_OF_STOCK,
                    "Số lượng tồn kho không đủ cho phân loại: " + variant.getSku()
            );
        }
    }

    private static CartResponse emptyCartResponse() {
        return new CartResponse(List.of(), 0, 0L);
    }
}
