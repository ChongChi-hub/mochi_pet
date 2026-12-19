package com.petcare.catalog.repository;

import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for active and soft-deleted {@link Product} entities.
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByIdAndDeletedAtIsNull(Long id);

    Optional<Product> findByIdAndStatusAndDeletedAtIsNull(Long id, ProductStatus status);

    Optional<Product> findBySlugAndDeletedAtIsNull(String slug);

    boolean existsBySlug(String slug);

    long countByStatusAndDeletedAtIsNull(ProductStatus status);
}
