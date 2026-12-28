package com.petcare.common.outbox;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for idempotent consumer deduplication markers.
 */
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, ProcessedEvent.ProcessedEventKey> {

    boolean existsByEventIdAndConsumerGroup(String eventId, String consumerGroup);
}
