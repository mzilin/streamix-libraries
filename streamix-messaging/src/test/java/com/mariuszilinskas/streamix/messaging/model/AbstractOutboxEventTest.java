package com.mariuszilinskas.streamix.messaging.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class AbstractOutboxEventTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Entity
    @NoArgsConstructor
    @Table(name = "test_outbox_events", schema = "test_schema")
    static class TestOutboxEvent extends AbstractOutboxEvent {
        TestOutboxEvent(
                String aggregateType,
                String aggregateId,
                String eventType,
                int eventVersion,
                OutboxDestination destination,
                String topic,
                String routingKey,
                String exchangeName,
                byte[] payload,
                JsonNode payloadJson,
                Integer schemaId,
                Instant createdAt
        ) {
            super(aggregateType, aggregateId, eventType, eventVersion, destination,
                    topic, routingKey, exchangeName, payload, payloadJson, schemaId, createdAt);
        }

    }

    private TestOutboxEvent kafkaEvent() {
        return new TestOutboxEvent("User", "user-1", "UserRegistered", 1,
                OutboxDestination.KAFKA, "user.topic", null, null,
                new byte[]{1, 2, 3}, null, 42, NOW);
    }

    private TestOutboxEvent rabbitEvent() {
        return new TestOutboxEvent("User", "user-1", "UserRegistered", 1,
                OutboxDestination.RABBITMQ, null, "user.registered", "events.exchange",
                new byte[]{1, 2, 3}, null, null, NOW);
    }

    // --- Construction ---

    @Test
    void kafkaEvent_setsFieldsCorrectly() {
        TestOutboxEvent event = kafkaEvent();
        assertThat(event.getAggregateType()).isEqualTo("User");
        assertThat(event.getAggregateId()).isEqualTo("user-1");
        assertThat(event.getEventType()).isEqualTo("UserRegistered");
        assertThat(event.getEventVersion()).isEqualTo(1);
        assertThat(event.getDestination()).isEqualTo(OutboxDestination.KAFKA);
        assertThat(event.getTopic()).isEqualTo("user.topic");
        assertThat(event.getRoutingKey()).isNull();
        assertThat(event.getExchangeName()).isNull();
        assertThat(event.getSchemaId()).isEqualTo(42);
        assertThat(event.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void rabbitEvent_setsFieldsCorrectly() {
        TestOutboxEvent event = rabbitEvent();
        assertThat(event.getRoutingKey()).isEqualTo("user.registered");
        assertThat(event.getExchangeName()).isEqualTo("events.exchange");
        assertThat(event.getTopic()).isNull();
        assertThat(event.getSchemaId()).isNull();
    }

    @Test
    void constructor_setsAttemptsZeroAndNextAttemptAtCreatedAt() {
        TestOutboxEvent event = kafkaEvent();
        assertThat(event.getAttempts()).isZero();
        assertThat(event.getNextAttemptAt()).isEqualTo(NOW);
    }

    @Test
    void operationalFields_areNullAfterConstruction() {
        TestOutboxEvent event = kafkaEvent();
        assertThat(event.getPublishedAt()).isNull();
        assertThat(event.getFailedAt()).isNull();
        assertThat(event.getLastError()).isNull();
        assertThat(event.getClaimedBy()).isNull();
        assertThat(event.getClaimedAt()).isNull();
        assertThat(event.getClaimToken()).isNull();
    }

    // --- Defensive copies ---

    @Test
    void constructor_storesDefensiveCopyOfPayload() {
        byte[] original = {1, 2, 3};
        TestOutboxEvent event = new TestOutboxEvent("User", "user-1", "UserRegistered", 1,
                OutboxDestination.KAFKA, "user.topic", null, null, original, null, null, NOW);

        original[0] = (byte) 0xFF;

        assertThat(event.getPayloadBytes()[0]).isEqualTo((byte) 0x01);
    }

    @Test
    void getPayload_returnsDefensiveCopy() {
        TestOutboxEvent event = kafkaEvent();

        byte[] retrieved = event.getPayloadBytes();
        retrieved[0] = (byte) 0xFF;

        assertThat(event.getPayloadBytes()[0]).isEqualTo((byte) 0x01);
    }

    @Test
    void getPayloadJson_returnsDefensiveCopy() throws Exception {
        JsonNode original = MAPPER.readTree("{\"key\": \"value\"}");
        TestOutboxEvent event = new TestOutboxEvent("User", "user-1", "UserRegistered", 1,
                OutboxDestination.KAFKA, "user.topic", null, null, new byte[]{1}, original, null, NOW);

        assertThat(event.getPayloadJson()).isEqualTo(original);
        assertThat(event.getPayloadJson()).isNotSameAs(event.getPayloadJson());
    }

    // --- State methods ---

    @Test
    void isPending_trueAfterConstruction() {
        assertThat(kafkaEvent().isPending()).isTrue();
    }

    @Test
    void isPublished_falseAfterConstruction() {
        assertThat(kafkaEvent().isPublished()).isFalse();
    }

    @Test
    void isFailed_falseAfterConstruction() {
        assertThat(kafkaEvent().isFailed()).isFalse();
    }

}
