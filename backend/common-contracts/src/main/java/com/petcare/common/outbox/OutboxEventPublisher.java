package com.petcare.common.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Records integration events into {@code outbox_events} within the active local DB transaction
 * while bridging in-process domain listeners until external Kafka relays take over.
 */
@Service
@ConditionalOnClass(name = "jakarta.persistence.Entity")
public class OutboxEventPublisher {

    private final ObjectProvider<OutboxEventRepository> outboxEventRepositoryProvider;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher applicationEventPublisher;

    public OutboxEventPublisher(
            ObjectProvider<OutboxEventRepository> outboxEventRepositoryProvider,
            ObjectMapper objectMapper,
            ApplicationEventPublisher applicationEventPublisher
    ) {
        this.outboxEventRepositoryProvider = outboxEventRepositoryProvider;
        this.objectMapper = objectMapper;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    public void publish(
            String aggregateType,
            String aggregateId,
            String eventType,
            String topic,
            Object eventPayload
    ) {
        OutboxEventRepository repository = outboxEventRepositoryProvider.getIfAvailable();
        if (repository != null) {
            OutboxEvent entry = new OutboxEvent();
            entry.setEventId(UUID.randomUUID().toString());
            entry.setAggregateType(aggregateType);
            entry.setAggregateId(aggregateId);
            entry.setEventType(eventType);
            entry.setTopic(topic);
            entry.setPayloadJson(serialize(eventPayload));
            entry.setPublishedAt(Instant.now());
            repository.save(entry);
        }
        applicationEventPublisher.publishEvent(eventPayload);
    }

    private String serialize(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            return "{\"error\":\"serialization_failed\"}";
        }
    }
}
