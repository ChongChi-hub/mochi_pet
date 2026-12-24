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
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.order.repository.OrderItemRepository;
import com.petcare.user.domain.User;
import com.petcare.user.repository.UserRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages customer product star ratings (default 5.0 when unreviewed) and comments.
 */
@Service
public class ProductReviewService {

    private final ProductRepository productRepository;
    private final ProductReviewRepository productReviewRepository;
    private final UserRepository userRepository;
    private final OrderItemRepository orderItemRepository;

    public ProductReviewService(
            ProductRepository productRepository,
            ProductReviewRepository productReviewRepository,
            UserRepository userRepository,
            OrderItemRepository orderItemRepository
    ) {
        this.productRepository = productRepository;
        this.productReviewRepository = productReviewRepository;
        this.userRepository = userRepository;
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
        User customer = userRepository.findById(principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản khách hàng"));

        String normalizedComment = InputValidationSupport.normalizeOptionalText(request.comment());
        boolean verified = orderItemRepository.existsCompletedPurchase(product.getId(), customer.getId());

        ProductReview review = productReviewRepository
                .findByProductIdAndCustomerId(product.getId(), customer.getId())
                .orElseGet(() -> {
                    ProductReview created = new ProductReview();
                    created.setProduct(product);
                    created.setCustomer(customer);
                    return created;
                });

        review.setRating(request.rating().shortValue());
        review.setComment(normalizedComment);
        review.setVerifiedPurchase(review.isVerifiedPurchase() || verified);
        productReviewRepository.saveAndFlush(review);

        return buildSummary(product.getId(), customer.getId());
    }

    @Transactional(readOnly = true)
    public List<AdminProductReviewResponse> listAdminReviews(boolean unrepliedOnly) {
        return productReviewRepository.findAllForAdminOrderByUpdatedAtDescIdDesc(unrepliedOnly).stream()
                .map(AdminProductReviewResponse::from)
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
        User admin = userRepository.findById(adminPrincipal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản quản trị"));

        String normalizedReply = InputValidationSupport.normalizeOptionalText(request.reply());
        if (normalizedReply == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập nội dung phản hồi.");
        }

        review.setAdminReply(normalizedReply);
        review.setAdminRepliedAt(Instant.now());
        review.setAdminRepliedBy(admin);
        ProductReview saved = productReviewRepository.saveAndFlush(review);
        return AdminProductReviewResponse.from(saved);
    }

    private ProductReviewSummaryResponse buildSummary(Long productId, Long viewerUserId) {
        List<ProductReview> reviews = productReviewRepository
                .findWithCustomerByProductIdOrderByUpdatedAtDescIdDesc(productId);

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
                .map(r -> ProductReviewItemResponse.from(r, viewerUserId))
                .toList();

        return new ProductReviewSummaryResponse(
                stats.averageRating(),
                stats.reviewCount(),
                ratingCounts,
                items
        );
    }

    private Product findActiveProductBySlug(String slug) {
        String normalizedSlug = InputValidationSupport.normalizeOptionalText(slug);
        if (normalizedSlug == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy sản phẩm");
        }
        return productRepository.findActiveDetailBySlug(normalizedSlug, ProductStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy sản phẩm"));
    }
}
