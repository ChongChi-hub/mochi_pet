package com.petcare.common.outbox;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for querying and persisting {@link OutboxEvent} records.
 */
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findTop100ByPublishedAtIsNullOrderByCreatedAtAscIdAsc();
}
