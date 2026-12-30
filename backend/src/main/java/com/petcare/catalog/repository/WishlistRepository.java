package com.petcare.catalog.repository;

import com.petcare.catalog.domain.WishlistItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {

    @EntityGraph(attributePaths = {"product", "product.category", "product.brand"})
    List<WishlistItem> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("SELECT w.product.id FROM WishlistItem w WHERE w.userId = :userId AND w.product.deletedAt IS NULL AND w.product.status = com.petcare.catalog.domain.ProductStatus.ACTIVE ORDER BY w.createdAt DESC")
    List<Long> findActiveProductIdsByUserId(@Param("userId") Long userId);

    Optional<WishlistItem> findByUserIdAndProductId(Long userId, Long productId);
}
