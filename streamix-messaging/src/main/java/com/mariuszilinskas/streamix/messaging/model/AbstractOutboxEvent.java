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

/**
 * Shared JPA mapping for outbox events.
 * Payload contains publishing bytes; payloadJson is diagnostic only.
 */
@MappedSuperclass
@Getter
public abstract class AbstractOutboxEvent {

    protected AbstractOutboxEvent() {}

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "aggregate_type", nullable = false, length = 100)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false)
    private String aggregateId;

    @Column(name = "event_type", nullable = false, length = 150)
    private String eventType;

    @Column(name = "event_version", nullable = false)
    private int eventVersion;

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
            String aggregateType,
            String aggregateId,
            String eventType,
            int eventVersion,
            OutboxDestination destination,
            String topic,
            String routingKey,
            String exchangeName,
            byte[] payloadBytes,
            JsonNode payloadJson,
            Integer schemaId,
            Instant createdAt
    ) {
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.eventVersion = eventVersion;
        this.destination = destination;
        this.topic = topic;
        this.routingKey = routingKey;
        this.exchangeName = exchangeName;
        this.payloadBytes = payloadBytes.clone();
        this.payloadJson = payloadJson == null ? null : payloadJson.deepCopy();
        this.schemaId = schemaId;
        this.createdAt = createdAt;
        this.attempts = 0;
        this.nextAttemptAt = createdAt;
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
