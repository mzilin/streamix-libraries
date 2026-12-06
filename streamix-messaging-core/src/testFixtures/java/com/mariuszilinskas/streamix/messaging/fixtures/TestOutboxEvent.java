package com.mariuszilinskas.streamix.messaging.fixtures;

import com.fasterxml.jackson.databind.JsonNode;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "test_outbox_events")
public class TestOutboxEvent extends AbstractOutboxEvent {

    protected TestOutboxEvent() {}

    public TestOutboxEvent(UUID aggregateId, String eventType, String topic,
                           byte[] payloadBytes, JsonNode payloadJson, Integer schemaId, Instant createdAt) {
        super(aggregateId, eventType, topic, payloadBytes, payloadJson, schemaId, createdAt);
    }

    public TestOutboxEvent(UUID aggregateId, String eventType,
                           String exchangeName, String routingKey, JsonNode payloadJson, Instant createdAt) {
        super(aggregateId, eventType, exchangeName, routingKey, payloadJson, createdAt);
    }
}
