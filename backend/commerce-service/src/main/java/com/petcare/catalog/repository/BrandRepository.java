package com.petcare.catalog.repository;

import com.petcare.catalog.domain.Brand;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link Brand}.
 */
public interface BrandRepository extends JpaRepository<Brand, Long> {

    Optional<Brand> findByNameIgnoreCase(String name);

    List<Brand> findAllByOrderByIdAsc();

    List<Brand> findAllByOrderByNameAscIdAsc();
}
