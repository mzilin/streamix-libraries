package com.mariuszilinskas.streamix.messaging.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AbstractOutboxEventTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final UUID AGGREGATE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Entity
    @Table(name = "test_outbox_events", schema = "test_schema")
    static class TestOutboxEvent extends AbstractOutboxEvent {
        TestOutboxEvent(UUID aggregateId, String eventType, String topic,
                        byte[] payloadBytes, JsonNode payloadJson, Integer schemaId, Instant createdAt) {
            super(aggregateId, eventType, topic, payloadBytes, payloadJson, schemaId, createdAt);
        }

        TestOutboxEvent(UUID aggregateId, String eventType,
                        String exchangeName, String routingKey, JsonNode payloadJson, Instant createdAt) {
            super(aggregateId, eventType, exchangeName, routingKey, payloadJson, createdAt);
        }
    }

    private TestOutboxEvent kafkaEvent() throws Exception {
        return new TestOutboxEvent(AGGREGATE_ID, "UserRegistered", "user.topic",
                new byte[]{1, 2, 3}, MAPPER.readTree("{}"), 42, NOW);
    }

    private TestOutboxEvent rabbitEvent() throws Exception {
        return new TestOutboxEvent(AGGREGATE_ID, "UserRegistered",
                "events.exchange", "user.registered", MAPPER.readTree("{}"), NOW);
    }

    // --- Construction ---

    @Test
    void kafkaEvent_setsFieldsCorrectly() throws Exception {
        TestOutboxEvent event = kafkaEvent();
        assertThat(event.getAggregateId()).isEqualTo(AGGREGATE_ID);
        assertThat(event.getEventType()).isEqualTo("UserRegistered");
        assertThat(event.getDestination()).isEqualTo(OutboxDestination.KAFKA);
        assertThat(event.getTopic()).isEqualTo("user.topic");
        assertThat(event.getSchemaId()).isEqualTo(42);
        assertThat(event.getCreatedAt()).isEqualTo(NOW);
        assertThat(event.getRoutingKey()).isNull();
        assertThat(event.getExchangeName()).isNull();
    }

    @Test
    void rabbitEvent_setsFieldsCorrectly() throws Exception {
        TestOutboxEvent event = rabbitEvent();
        assertThat(event.getAggregateId()).isEqualTo(AGGREGATE_ID);
        assertThat(event.getDestination()).isEqualTo(OutboxDestination.RABBITMQ);
        assertThat(event.getExchangeName()).isEqualTo("events.exchange");
        assertThat(event.getRoutingKey()).isEqualTo("user.registered");
        assertThat(event.getTopic()).isNull();
        assertThat(event.getSchemaId()).isNull();
        assertThat(event.getPayloadBytes()).isNull();
    }

    @Test
    void constructor_setsAttemptsZeroAndNextAttemptAtCreatedAt() throws Exception {
        TestOutboxEvent event = kafkaEvent();
        assertThat(event.getAttempts()).isZero();
        assertThat(event.getNextAttemptAt()).isEqualTo(NOW);
    }

    @Test
    void operationalFields_areNullAfterConstruction() throws Exception {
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
    void constructor_storesDefensiveCopyOfPayloadBytes() throws Exception {
        byte[] original = {1, 2, 3};
        TestOutboxEvent event = new TestOutboxEvent(AGGREGATE_ID, "UserRegistered", "user.topic",
                original, MAPPER.readTree("{}"), null, NOW);

        original[0] = (byte) 0xFF;

        assertThat(event.getPayloadBytes()[0]).isEqualTo((byte) 0x01);
    }

    @Test
    void getPayloadBytes_returnsDefensiveCopy() throws Exception {
        TestOutboxEvent event = kafkaEvent();

        byte[] retrieved = event.getPayloadBytes();
        retrieved[0] = (byte) 0xFF;

        assertThat(event.getPayloadBytes()[0]).isEqualTo((byte) 0x01);
    }

    @Test
    void getPayloadJson_returnsDefensiveCopy() throws Exception {
        JsonNode original = MAPPER.readTree("{\"key\": \"value\"}");
        TestOutboxEvent event = new TestOutboxEvent(AGGREGATE_ID, "UserRegistered", "user.topic",
                new byte[]{1}, original, null, NOW);

        assertThat(event.getPayloadJson()).isEqualTo(original);
        assertThat(event.getPayloadJson()).isNotSameAs(event.getPayloadJson());
    }

    // --- State methods ---

    @Test
    void isPending_trueAfterConstruction() throws Exception {
        assertThat(kafkaEvent().isPending()).isTrue();
    }

    @Test
    void isPublished_falseAfterConstruction() throws Exception {
        assertThat(kafkaEvent().isPublished()).isFalse();
    }

    @Test
    void isFailed_falseAfterConstruction() throws Exception {
        assertThat(kafkaEvent().isFailed()).isFalse();
    }

}
