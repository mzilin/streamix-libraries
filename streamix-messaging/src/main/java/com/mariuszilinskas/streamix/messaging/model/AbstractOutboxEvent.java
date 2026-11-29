
package com.mariuszilinskas.streamix.messaging.model;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@MappedSuperclass
@Getter
public abstract class AbstractOutboxEvent {

    protected AbstractOutboxEvent() {}

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;

    @Column(name = "event_type", nullable = false, length = 150)
    private String eventType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OutboxDestination destination;

    @Column
    private String topic;

    @Column(name = "routing_key")
    private String routingKey;

    @Column(name = "exchange_name")
    private String exchangeName;

    @Column(name = "payload_bytes", columnDefinition = "BYTEA")
    private byte[] payloadBytes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload_json", columnDefinition = "JSONB")
    private JsonNode payloadJson;

    @Column(name = "schema_id")
    private Integer schemaId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "failed_at")
    private Instant failedAt;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "claimed_by")
    private String claimedBy;

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "claim_token")
    private UUID claimToken;

    protected AbstractOutboxEvent(
            UUID aggregateId,
            String eventType,
            String topic,
            byte[] payloadBytes,
            JsonNode payloadJson,
            Integer schemaId,
            Instant createdAt
    ) {
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.destination = OutboxDestination.KAFKA;
        this.topic = topic;
        this.payloadBytes = payloadBytes.clone();
        this.payloadJson = payloadJson.deepCopy();
        this.schemaId = schemaId;
        initializeTimestamps(createdAt);
    }

    protected AbstractOutboxEvent(
            UUID aggregateId,
            String eventType,
            String exchangeName,
            String routingKey,
            JsonNode payloadJson,
            Instant createdAt
    ) {
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.destination = OutboxDestination.RABBITMQ;
        this.exchangeName = exchangeName;
        this.routingKey = routingKey;
        this.payloadJson = payloadJson.deepCopy();
        initializeTimestamps(createdAt);
    }

    private void initializeTimestamps(Instant createdAt) {
        this.createdAt = createdAt;
        this.nextAttemptAt = createdAt;
        this.attempts = 0;
    }

    public byte[] getPayloadBytes() {
        return payloadBytes == null ? null : payloadBytes.clone();
    }

    public JsonNode getPayloadJson() {
        return payloadJson == null ? null : payloadJson.deepCopy();
    }

    public boolean isPublished() {
        return publishedAt != null;
    }

    public boolean isFailed() {
        return failedAt != null;
    }

    public boolean isPending() {
        return publishedAt == null && failedAt == null;
    }

}
