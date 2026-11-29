package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Both save variants use MANDATORY propagation — they must be called within an existing transaction
 * so the domain write and outbox insert commit atomically. Calling outside a transaction throws
 * IllegalTransactionStateException at the call site.
 */
public abstract class AbstractOutboxService<T extends AbstractOutboxEvent> implements OutboxService {

    private final OutboxEventRepositoryBase<T> repository;

    protected AbstractOutboxService(OutboxEventRepositoryBase<T> repository) {
        this.repository = repository;
    }

    protected abstract T createEvent();

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void save(
            OutboxDestination destination,
            String aggregateType,
            String aggregateId,
            String eventType,
            int eventVersion,
            String topic,
            byte[] payload
    ) {
        save(destination, aggregateType, aggregateId, eventType, eventVersion, topic, payload, null, null);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void save(
            OutboxDestination destination,
            String aggregateType,
            String aggregateId,
            String eventType,
            int eventVersion,
            String topic,
            byte[] payload,
            JsonNode payloadJson,
            Integer schemaId
    ) {
        T event = createEvent();
        event.setDestination(destination);
        event.setAggregateType(aggregateType);
        event.setAggregateId(aggregateId);
        event.setEventType(eventType);
        event.setEventVersion(eventVersion);
        if (destination == OutboxDestination.KAFKA) {
            event.setTopic(topic);
        } else {
            event.setRoutingKey(topic);
        }
        event.setPayload(payload);
        event.setPayloadJson(payloadJson);
        event.setSchemaId(schemaId);
        repository.save(event);
    }

}
