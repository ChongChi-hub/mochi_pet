package com.petcare.booking.repository;

import com.petcare.booking.domain.ServicePriceRule;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link ServicePriceRule}.
 */
public interface ServicePriceRuleRepository extends JpaRepository<ServicePriceRule, Long> {

    List<ServicePriceRule> findByServiceIdOrderBySpeciesAscMinWeightKgAsc(Long serviceId);

    List<ServicePriceRule> findByServiceIdInOrderByIdAsc(Collection<Long> serviceIds);
}
