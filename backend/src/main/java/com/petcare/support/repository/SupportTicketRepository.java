package com.petcare.support.repository;

import com.petcare.support.domain.SupportTicket;
import com.petcare.support.domain.SupportTicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Spring Data JPA repository for {@link SupportTicket} entities and badge counts.
 */
public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long>, JpaSpecificationExecutor<SupportTicket> {

    Page<SupportTicket> findByCustomerIdOrderByLastMessageAtDescIdDesc(Long customerId, Pageable pageable);

    boolean existsByIdAndCustomerId(Long id, Long customerId);

    long countByCustomerIdAndUnreadByCustomerTrue(Long customerId);

    long countByUnreadByAdminTrueOrStatus(SupportTicketStatus status);
}
