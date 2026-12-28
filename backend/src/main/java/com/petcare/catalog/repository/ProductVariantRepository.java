package com.petcare.catalog.repository;

import com.petcare.catalog.domain.ProductVariant;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link ProductVariant} with pessimistic locking and atomic stock updates.
 */
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM ProductVariant v WHERE v.id = :id")
    Optional<ProductVariant> findByIdForUpdate(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE ProductVariant v
            SET v.stockQty = v.stockQty - :qty,
                v.version = v.version + 1
            WHERE v.id = :id
              AND v.stockQty >= :qty
            """)
    int decrementStockIfAvailable(@Param("id") Long id, @Param("qty") int qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE ProductVariant v
            SET v.stockQty = v.stockQty + :qty,
                v.version = v.version + 1
            WHERE v.id = :id
            """)
    int incrementStock(@Param("id") Long id, @Param("qty") int qty);

    List<ProductVariant> findByProductIdOrderByIdAsc(Long productId);

    List<ProductVariant> findByProductIdInOrderByIdAsc(Collection<Long> productIds);

    @Query("SELECT v FROM ProductVariant v JOIN FETCH v.product WHERE v.id IN :ids")
    List<ProductVariant> findWithProductByIdIn(@Param("ids") Collection<Long> ids);

    Optional<ProductVariant> findBySku(String sku);

    boolean existsBySku(String sku);

    @Query("""
            SELECT COUNT(v.id)
            FROM ProductVariant v
            WHERE v.product.deletedAt IS NULL
              AND v.product.status = com.petcare.catalog.domain.ProductStatus.ACTIVE
              AND v.stockQty <= :threshold
            """)
    long countActiveLowStockVariants(@Param("threshold") int threshold);
}
