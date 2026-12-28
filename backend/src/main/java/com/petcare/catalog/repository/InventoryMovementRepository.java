package com.petcare.catalog.repository;

import com.petcare.catalog.domain.InventoryMovement;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link InventoryMovement}.
 */
public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {

    List<InventoryMovement> findByVariantIdOrderByCreatedAtDescIdDesc(Long variantId);

    Page<InventoryMovement> findByVariantIdOrderByCreatedAtDescIdDesc(Long variantId, Pageable pageable);
}
