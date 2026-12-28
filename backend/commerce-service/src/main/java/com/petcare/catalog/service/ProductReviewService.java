package com.petcare.catalog.service;

import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductReview;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.dto.AdminProductReviewResponse;
import com.petcare.catalog.dto.AdminReplyReviewRequest;
import com.petcare.catalog.dto.CreateProductReviewRequest;
import com.petcare.catalog.dto.ProductRatingStats;
import com.petcare.catalog.dto.ProductReviewItemResponse;
import com.petcare.catalog.dto.ProductReviewSummaryResponse;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.catalog.repository.ProductReviewRepository;
import com.petcare.catalog.repository.ProductReviewRepository.ProductRatingAggregate;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.order.repository.OrderItemRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages customer product star ratings (default 5.0 when unreviewed) and comments.
 */
@Service
public class ProductReviewService {

    private final ProductRepository productRepository;
    private final ProductReviewRepository productReviewRepository;
    private final IdentityPort identityPort;
    private final OrderItemRepository orderItemRepository;

    public ProductReviewService(
            ProductRepository productRepository,
            ProductReviewRepository productReviewRepository,
            IdentityPort identityPort,
            OrderItemRepository orderItemRepository
    ) {
        this.productRepository = productRepository;
        this.productReviewRepository = productReviewRepository;
        this.identityPort = identityPort;
        this.orderItemRepository = orderItemRepository;
    }

    @Transactional(readOnly = true)
    public Map<Long, ProductRatingStats> getRatingStatsByProductIds(Collection<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Map.of();
        }
        List<ProductRatingAggregate> aggregates = productReviewRepository.aggregateRatingsByProductIdIn(productIds);
        Map<Long, ProductRatingStats> statsById = new LinkedHashMap<>();
        for (ProductRatingAggregate agg : aggregates) {
            long count = agg.getReviewCount() != null ? agg.getReviewCount() : 0L;
            long sum = agg.getRatingSum() != null ? agg.getRatingSum() : 0L;
            statsById.put(agg.getProductId(), ProductRatingStats.fromAggregate(count, sum));
        }
        return statsById;
    }

    @Transactional(readOnly = true)
    public ProductReviewSummaryResponse getProductReviews(String slug, AuthPrincipal viewer) {
        Product product = findActiveProductBySlug(slug);
        Long viewerUserId = viewer != null ? viewer.userId() : null;
        return buildSummary(product.getId(), viewerUserId);
    }

    @Transactional
    public ProductReviewSummaryResponse submitReview(
            String slug,
            CreateProductReviewRequest request,
            AuthPrincipal principal
    ) {
        Product product = findActiveProductBySlug(slug);
        UserSnapshot customer = identityPort.findUserById(principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản khách hàng"));

        String normalizedComment = InputValidationSupport.normalizeOptionalText(request.comment());
        boolean verified = orderItemRepository.existsCompletedPurchase(product.getId(), customer.id());

        ProductReview review = productReviewRepository
                .findByProductIdAndCustomerId(product.getId(), customer.id())
                .orElseGet(() -> {
                    ProductReview created = new ProductReview();
                    created.setProduct(product);
                    created.setCustomerId(customer.id());
                    return created;
                });

        review.setAuthorName(customer.fullName());
        review.setRating(request.rating().shortValue());
        review.setComment(normalizedComment);
        review.setVerifiedPurchase(review.isVerifiedPurchase() || verified);
        productReviewRepository.saveAndFlush(review);

        return buildSummary(product.getId(), customer.id());
    }

    @Transactional(readOnly = true)
    public List<AdminProductReviewResponse> listAdminReviews(boolean unrepliedOnly) {
        List<ProductReview> reviews = productReviewRepository.findAllForAdminOrderByUpdatedAtDescIdDesc(unrepliedOnly);
        Map<Long, UserSnapshot> adminsById = resolveAdminAuthors(reviews);
        return reviews.stream()
                .map(review -> AdminProductReviewResponse.from(
                        review,
                        resolveAdminAuthorName(review, adminsById)
                ))
                .toList();
    }

    @Transactional
    public AdminProductReviewResponse replyToReview(
            Long reviewId,
            AdminReplyReviewRequest request,
            AuthPrincipal adminPrincipal
    ) {
        ProductReview review = productReviewRepository.findDetailedById(reviewId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đánh giá sản phẩm"));
        UserSnapshot admin = identityPort.findUserById(adminPrincipal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản quản trị"));

        String normalizedReply = InputValidationSupport.normalizeOptionalText(request.reply());
        if (normalizedReply == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập nội dung phản hồi.");
        }

        review.setAdminReply(normalizedReply);
        review.setAdminRepliedAt(Instant.now());
        review.setAdminRepliedById(admin.id());
        ProductReview saved = productReviewRepository.saveAndFlush(review);
        return AdminProductReviewResponse.from(saved, admin.fullName());
    }

    private ProductReviewSummaryResponse buildSummary(Long productId, Long viewerUserId) {
        List<ProductReview> reviews = productReviewRepository
                .findByProductIdOrderByUpdatedAtDescIdDesc(productId);
        Map<Long, UserSnapshot> adminsById = resolveAdminAuthors(reviews);

        Map<Integer, Long> ratingCounts = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            ratingCounts.put(star, 0L);
        }

        long sum = 0L;
        for (ProductReview r : reviews) {
            int stars = r.getRating();
            sum += stars;
            ratingCounts.computeIfPresent(stars, (k, v) -> v + 1L);
        }

        ProductRatingStats stats = ProductRatingStats.fromAggregate(reviews.size(), sum);
        List<ProductReviewItemResponse> items = reviews.stream()
                .map(r -> ProductReviewItemResponse.from(
                        r,
                        viewerUserId,
                        resolveAdminAuthorName(r, adminsById)
                ))
                .toList();

        return new ProductReviewSummaryResponse(
                stats.averageRating(),
                stats.reviewCount(),
                ratingCounts,
                items
        );
    }

    private Map<Long, UserSnapshot> resolveAdminAuthors(List<ProductReview> reviews) {
        Set<Long> adminIds = reviews.stream()
                .map(ProductReview::getAdminRepliedById)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return identityPort.findUsersByIds(adminIds);
    }

    private static String resolveAdminAuthorName(ProductReview review, Map<Long, UserSnapshot> adminsById) {
        if (review.getAdminRepliedById() == null) {
            return null;
        }
        UserSnapshot admin = adminsById.get(review.getAdminRepliedById());
        return admin != null ? admin.fullName() : null;
    }

    private Product findActiveProductBySlug(String slug) {
        return productRepository.findActiveDetailBySlug(slug, ProductStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy sản phẩm"));
    }
}
