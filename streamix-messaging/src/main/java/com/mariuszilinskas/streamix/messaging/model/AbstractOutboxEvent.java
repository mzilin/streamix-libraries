package com.mariuszilinskas.streamix.messaging.model;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@MappedSuperclass
@Getter
public abstract class AbstractOutboxEvent {

    @SuppressWarnings("unused")
    protected AbstractOutboxEvent() {}

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    @Setter
    private UUID id;

    @Column(name = "aggregate_type", nullable = false, length = 100)
    @Setter
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false, length = 255)
    @Setter
    private String aggregateId;

    @Column(name = "event_type", nullable = false, length = 150)
    @Setter
    private String eventType;

    @Column(name = "event_version", nullable = false)
    @Setter
    private int eventVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Setter
    private OutboxDestination destination;

    /** Kafka topic. Null for RabbitMQ events — use {@code routingKey} instead. */
    @Column(length = 255)
    @Setter
    private String topic;

    /** RabbitMQ routing key. Null for Kafka events — use {@code topic} instead. */
    @Column(name = "routing_key", length = 255)
    @Setter
    private String routingKey;

    /** RabbitMQ exchange override. Null falls back to the configured default exchange. */
    @Column(name = "exchange_name", length = 255)
    @Setter
    private String exchangeName;

    @Column(nullable = false, columnDefinition = "BYTEA")
    private byte[] payload;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload_json", columnDefinition = "jsonb")
    @Setter
    private JsonNode payloadJson;

    @Column(name = "schema_id")
    @Setter
    private Integer schemaId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(nullable = false)
    @Setter
    private int attempts = 0;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "failed_at")
    private Instant failedAt;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "claimed_by", length = 255)
    private String claimedBy;

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "claim_token")
    private UUID claimToken;

    public void setPayload(byte[] payload) {
        this.payload = payload != null ? payload.clone() : null;
    }

    public byte[] getPayload() {
        return payload != null ? payload.clone() : null;
    }

}
