package com.petcare.support.repository;

import com.petcare.support.domain.SupportMessage;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link SupportMessage} records.
 */
public interface SupportMessageRepository extends JpaRepository<SupportMessage, Long> {

    @Query("""
            SELECT m FROM SupportMessage m
            JOIN FETCH m.sender
            WHERE m.ticket.id = :ticketId
            ORDER BY m.createdAt ASC, m.id ASC
            """)
    List<SupportMessage> findByTicketIdWithSenderOrderByCreatedAtAscIdAsc(@Param("ticketId") Long ticketId);

    @Query(value = """
            SELECT DISTINCT ON (ticket_id) ticket_id, content
            FROM support_messages
            WHERE ticket_id IN (:ticketIds)
            ORDER BY ticket_id, created_at DESC, id DESC
            """, nativeQuery = true)
    List<Object[]> findLatestMessageContentsByTicketIds(@Param("ticketIds") Collection<Long> ticketIds);
}
