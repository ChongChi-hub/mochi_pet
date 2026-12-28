package com.petcare.catalog.repository;

import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for active and soft-deleted {@link Product} entities.
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByIdAndDeletedAtIsNull(Long id);

    Optional<Product> findByIdAndStatusAndDeletedAtIsNull(Long id, ProductStatus status);

    Optional<Product> findBySlug(String slug);

    Optional<Product> findBySlugAndDeletedAtIsNull(String slug);

    @Query("""
            SELECT p FROM Product p
            JOIN FETCH p.category
            LEFT JOIN FETCH p.brand
            WHERE p.slug = :slug
              AND p.status = :status
              AND p.deletedAt IS NULL
            """)
    Optional<Product> findActiveDetailBySlug(
            @Param("slug") String slug,
            @Param("status") ProductStatus status
    );

    @Query("""
            SELECT p FROM Product p
            JOIN FETCH p.category
            LEFT JOIN FETCH p.brand
            WHERE p.id IN :ids
            """)
    List<Product> findWithCategoryAndBrandByIdIn(@Param("ids") Collection<Long> ids);

    boolean existsBySlug(String slug);

    boolean existsByCategoryIdAndDeletedAtIsNull(Long categoryId);

    long countByStatusAndDeletedAtIsNull(ProductStatus status);

    List<Product> findAllByStatusAndDeletedAtIsNullOrderByIdDesc(ProductStatus status);
}
