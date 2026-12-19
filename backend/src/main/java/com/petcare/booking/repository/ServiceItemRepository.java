package com.petcare.booking.repository;

import com.petcare.booking.domain.ServiceItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link ServiceItem}.
 */
public interface ServiceItemRepository extends JpaRepository<ServiceItem, Long> {

    List<ServiceItem> findByIsActiveTrueOrderByIdAsc();

    List<ServiceItem> findAllByOrderByIdAsc();
}
