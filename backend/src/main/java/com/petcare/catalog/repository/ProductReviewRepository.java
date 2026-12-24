package com.petcare.catalog.repository;

import com.petcare.catalog.domain.ProductReview;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link ProductReview} queries and star rating aggregations.
 */
public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {

    @Query("""
            SELECT r FROM ProductReview r
            JOIN FETCH r.customer
            LEFT JOIN FETCH r.adminRepliedBy
            WHERE r.product.id = :productId
            ORDER BY r.updatedAt DESC, r.id DESC
            """)
    List<ProductReview> findWithCustomerByProductIdOrderByUpdatedAtDescIdDesc(@Param("productId") Long productId);

    @Query("""
            SELECT r FROM ProductReview r
            JOIN FETCH r.product
            JOIN FETCH r.customer
            LEFT JOIN FETCH r.adminRepliedBy
            WHERE (:unrepliedOnly = false OR r.adminReply IS NULL)
            ORDER BY r.updatedAt DESC, r.id DESC
            """)
    List<ProductReview> findAllForAdminOrderByUpdatedAtDescIdDesc(@Param("unrepliedOnly") boolean unrepliedOnly);

    @Query("""
            SELECT r FROM ProductReview r
            JOIN FETCH r.product
            JOIN FETCH r.customer
            LEFT JOIN FETCH r.adminRepliedBy
            WHERE r.id = :id
            """)
    Optional<ProductReview> findDetailedById(@Param("id") Long id);

    Optional<ProductReview> findByProductIdAndCustomerId(Long productId, Long customerId);

    @Query("""
            SELECT r.product.id AS productId,
                   COUNT(r.id) AS reviewCount,
                   COALESCE(SUM(r.rating), 0) AS ratingSum
            FROM ProductReview r
            WHERE r.product.id IN :productIds
            GROUP BY r.product.id
            """)
    List<ProductRatingAggregate> aggregateRatingsByProductIdIn(@Param("productIds") Collection<Long> productIds);

    interface ProductRatingAggregate {
        Long getProductId();

        Long getReviewCount();

        Long getRatingSum();
    }
}
