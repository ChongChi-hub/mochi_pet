package com.petcare.catalog.service;

import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductImage;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.WishlistItem;
import com.petcare.catalog.dto.ProductRatingStats;
import com.petcare.catalog.dto.ProductSummaryResponse;
import com.petcare.catalog.dto.WishlistToggleResponse;
import com.petcare.catalog.repository.ProductImageRepository;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.catalog.repository.WishlistRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service managing customer saved product wishlists.
 */
@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductReviewService productReviewService;

    public WishlistService(
            WishlistRepository wishlistRepository,
            ProductRepository productRepository,
            ProductVariantRepository productVariantRepository,
            ProductImageRepository productImageRepository,
            ProductReviewService productReviewService
    ) {
        this.wishlistRepository = wishlistRepository;
        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.productImageRepository = productImageRepository;
        this.productReviewService = productReviewService;
    }

    @Transactional(readOnly = true)
    public List<ProductSummaryResponse> getMyWishlist(AuthPrincipal principal) {
        List<WishlistItem> items = wishlistRepository.findByUserIdOrderByCreatedAtDesc(principal.userId());
        List<Product> activeProducts = items.stream()
                .map(WishlistItem::getProduct)
                .filter(p -> p.getDeletedAt() == null && p.getStatus() == ProductStatus.ACTIVE)
                .toList();

        if (activeProducts.isEmpty()) {
            return List.of();
        }

        List<Long> productIds = activeProducts.stream().map(Product::getId).toList();
        Map<Long, List<ProductVariant>> variantsByProduct = productVariantRepository
                .findByProductIdInOrderByIdAsc(productIds).stream()
                .collect(Collectors.groupingBy(v -> v.getProduct().getId()));
        Map<Long, List<ProductImage>> imagesByProduct = productImageRepository
                .findByProductIdInOrderBySortOrderAscIdAsc(productIds).stream()
                .collect(Collectors.groupingBy(img -> img.getProduct().getId()));
        Map<Long, ProductRatingStats> ratingsByProduct = productReviewService.getRatingStatsByProductIds(productIds);

        return activeProducts.stream()
                .map(p -> ProductSummaryResponse.from(
                        p,
                        variantsByProduct.getOrDefault(p.getId(), List.of()),
                        imagesByProduct.getOrDefault(p.getId(), List.of()),
                        ratingsByProduct.getOrDefault(p.getId(), ProductRatingStats.DEFAULT_FIVE_STAR)
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Long> getMyWishlistIds(AuthPrincipal principal) {
        return wishlistRepository.findActiveProductIdsByUserId(principal.userId());
    }

    @Transactional
    public WishlistToggleResponse toggleProduct(Long productId, AuthPrincipal principal) {
        Product product = productRepository.findByIdAndStatusAndDeletedAtIsNull(productId, ProductStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Sản phẩm không tồn tại hoặc đã ngừng bán."));

        var existing = wishlistRepository.findByUserIdAndProductId(principal.userId(), productId);
        boolean wishlisted;
        if (existing.isPresent()) {
            wishlistRepository.delete(existing.get());
            wishlistRepository.flush();
            wishlisted = false;
        } else {
            WishlistItem item = new WishlistItem();
            item.setUserId(principal.userId());
            item.setProduct(product);
            wishlistRepository.save(item);
            wishlistRepository.flush();
            wishlisted = true;
        }
        return new WishlistToggleResponse(
                wishlisted,
                wishlistRepository.findActiveProductIdsByUserId(principal.userId())
        );
    }

    @Transactional
    public WishlistToggleResponse removeProduct(Long productId, AuthPrincipal principal) {
        wishlistRepository.findByUserIdAndProductId(principal.userId(), productId)
                .ifPresent(item -> {
                    wishlistRepository.delete(item);
                    wishlistRepository.flush();
                });
        return new WishlistToggleResponse(
                false,
                wishlistRepository.findActiveProductIdsByUserId(principal.userId())
        );
    }
}
