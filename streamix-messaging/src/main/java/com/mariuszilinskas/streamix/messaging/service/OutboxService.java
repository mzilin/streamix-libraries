package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;

/**
 * Persists domain events to the outbox table. Must be called within the caller's transaction
 * so the business write and outbox write commit atomically.
 *
 * <p>The {@code topic} parameter is the Kafka topic for {@code KAFKA} destination events, and
 * the RabbitMQ routing key for {@code RABBITMQ} destination events.
 *
 * <p>Kafka {@code payload}: Avro wire-format bytes. RabbitMQ {@code payload}: JSON bytes.
 * {@code payloadJson} is for debugging only — redact sensitive fields before passing.
 */
public interface OutboxService {

    void save(
            OutboxDestination destination,
            String aggregateType,
            String aggregateId,
            String eventType,
            int eventVersion,
            String topic,
            byte[] payload
    );

    void save(
            OutboxDestination destination,
            String aggregateType,
            String aggregateId,
            String eventType,
            int eventVersion,
            String topic,
            byte[] payload,
            JsonNode payloadJson,
            Integer schemaId
    );

}
