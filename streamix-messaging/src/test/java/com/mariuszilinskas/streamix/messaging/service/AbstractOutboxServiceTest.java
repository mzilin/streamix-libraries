package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.ByteBuffer;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AbstractOutboxServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
    private static final UUID AGGREGATE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock private OutboxEventRepositoryBase<TestOutboxEvent> repository;
    @Mock private KafkaAvroSerializer kafkaAvroSerializer;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private TestOutboxService service;

    @BeforeEach
    void setUp() {
        service = new TestOutboxService(repository, objectMapper, kafkaAvroSerializer, FIXED_CLOCK);
    }

    // --- Inner test infrastructure ---

    @Entity
    @Table(name = "test_outbox_events")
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

    static class TestOutboxService extends AbstractOutboxService<TestOutboxEvent> {
        TestOutboxService(OutboxEventRepositoryBase<TestOutboxEvent> repository,
                          ObjectMapper objectMapper,
                          KafkaAvroSerializer kafkaAvroSerializer,
                          Clock clock) {
            super(repository, objectMapper, kafkaAvroSerializer, clock);
        }

        @Override
        protected TestOutboxEvent createKafkaEvent(UUID aggregateId, String eventType, String topic,
                byte[] payloadBytes, JsonNode payloadJson, Integer schemaId, Instant createdAt) {
            return new TestOutboxEvent(aggregateId, eventType, topic, payloadBytes, payloadJson, schemaId, createdAt);
        }

        @Override
        protected TestOutboxEvent createRabbitMqEvent(UUID aggregateId, String eventType,
                String exchangeName, String routingKey, JsonNode payloadJson, Instant createdAt) {
            return new TestOutboxEvent(aggregateId, eventType, exchangeName, routingKey, payloadJson, createdAt);
        }
    }

    private static byte[] confluentPayload(int schemaId) {
        byte[] bytes = new byte[6];
        bytes[0] = 0;
        ByteBuffer.wrap(bytes, 1, Integer.BYTES).putInt(schemaId);
        return bytes;
    }

    // --- saveKafka: happy path ---

    @Test
    void saveKafka_savesEventWithCorrectFields() {
        byte[] wireBytes = confluentPayload(42);
        when(kafkaAvroSerializer.serialize("user.topic", "data")).thenReturn(wireBytes);

        service.saveKafka(AGGREGATE_ID, "UserRegistered", "user.topic", "data");

        ArgumentCaptor<TestOutboxEvent> captor = ArgumentCaptor.forClass(TestOutboxEvent.class);
        verify(repository).save(captor.capture());
        TestOutboxEvent saved = captor.getValue();

        assertThat(saved.getAggregateId()).isEqualTo(AGGREGATE_ID);
        assertThat(saved.getEventType()).isEqualTo("UserRegistered");
        assertThat(saved.getDestination()).isEqualTo(OutboxDestination.KAFKA);
        assertThat(saved.getTopic()).isEqualTo("user.topic");
        assertThat(saved.getSchemaId()).isEqualTo(42);
        assertThat(saved.getCreatedAt()).isEqualTo(FIXED_NOW);
        assertThat(saved.getRoutingKey()).isNull();
        assertThat(saved.getExchangeName()).isNull();
        assertThat(saved.getPayloadBytes()).isEqualTo(wireBytes);
        assertThat(saved.getPayloadJson()).isNotNull();
    }

    // --- saveKafka: validation ---

    @Test
    void saveKafka_throwsOnNullAggregateId() {
        assertThatThrownBy(() -> service.saveKafka(null, "UserRegistered", "user.topic", "data"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void saveKafka_throwsOnNullEventType() {
        assertThatThrownBy(() -> service.saveKafka(AGGREGATE_ID, null, "user.topic", "data"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");
    }

    @Test
    void saveKafka_throwsOnBlankEventType() {
        assertThatThrownBy(() -> service.saveKafka(AGGREGATE_ID, "  ", "user.topic", "data"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");
    }

    @Test
    void saveKafka_throwsOnNullTopic() {
        assertThatThrownBy(() -> service.saveKafka(AGGREGATE_ID, "UserRegistered", null, "data"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Kafka topic");
    }

    @Test
    void saveKafka_throwsOnBlankTopic() {
        assertThatThrownBy(() -> service.saveKafka(AGGREGATE_ID, "UserRegistered", "  ", "data"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Kafka topic");
    }

    @Test
    void saveKafka_throwsOnNullPayload() {
        assertThatThrownBy(() -> service.saveKafka(AGGREGATE_ID, "UserRegistered", "user.topic", null))
                .isInstanceOf(NullPointerException.class);
    }

    // --- saveKafka: Confluent wire format ---

    @Test
    void saveKafka_throwsWhenSerializerReturnsNull() {
        when(kafkaAvroSerializer.serialize(any(), any())).thenReturn(null);
        assertThatThrownBy(() -> service.saveKafka(AGGREGATE_ID, "UserRegistered", "user.topic", "data"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void saveKafka_throwsOnTooShortPayload() {
        when(kafkaAvroSerializer.serialize(any(), any())).thenReturn(new byte[4]);
        assertThatThrownBy(() -> service.saveKafka(AGGREGATE_ID, "UserRegistered", "user.topic", "data"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid Confluent Avro wire-format payload");
    }

    @Test
    void saveKafka_throwsOnInvalidMagicByte() {
        byte[] badMagic = confluentPayload(1);
        badMagic[0] = 0x01;
        when(kafkaAvroSerializer.serialize(any(), any())).thenReturn(badMagic);
        assertThatThrownBy(() -> service.saveKafka(AGGREGATE_ID, "UserRegistered", "user.topic", "data"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid Confluent Avro wire-format payload");
    }

    @Test
    void saveKafka_extractsSchemaIdFromConfluentWireFormat() {
        when(kafkaAvroSerializer.serialize(any(), any())).thenReturn(confluentPayload(999));

        service.saveKafka(AGGREGATE_ID, "UserRegistered", "user.topic", "data");

        ArgumentCaptor<TestOutboxEvent> captor = ArgumentCaptor.forClass(TestOutboxEvent.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getSchemaId()).isEqualTo(999);
    }

    // --- saveRabbitMq: happy path ---

    @Test
    void saveRabbitMq_savesEventWithCorrectFields() {
        service.saveRabbitMq(AGGREGATE_ID, "OrderPlaced", "events.exchange", "order.placed", Map.of("x", 1));

        ArgumentCaptor<TestOutboxEvent> captor = ArgumentCaptor.forClass(TestOutboxEvent.class);
        verify(repository).save(captor.capture());
        TestOutboxEvent saved = captor.getValue();

        assertThat(saved.getAggregateId()).isEqualTo(AGGREGATE_ID);
        assertThat(saved.getEventType()).isEqualTo("OrderPlaced");
        assertThat(saved.getDestination()).isEqualTo(OutboxDestination.RABBITMQ);
        assertThat(saved.getRoutingKey()).isEqualTo("order.placed");
        assertThat(saved.getExchangeName()).isEqualTo("events.exchange");
        assertThat(saved.getTopic()).isNull();
        assertThat(saved.getSchemaId()).isNull();
        assertThat(saved.getCreatedAt()).isEqualTo(FIXED_NOW);
    }

    @Test
    void saveRabbitMq_storesPayloadJson_andNoBytesPayload() {
        service.saveRabbitMq(AGGREGATE_ID, "OrderPlaced", "events.exchange", "order.placed", Map.of("key", "hello"));

        ArgumentCaptor<TestOutboxEvent> captor = ArgumentCaptor.forClass(TestOutboxEvent.class);
        verify(repository).save(captor.capture());
        TestOutboxEvent saved = captor.getValue();

        assertThat(saved.getPayloadJson()).isNotNull();
        assertThat(saved.getPayloadJson().get("key").asText()).isEqualTo("hello");
        assertThat(saved.getPayloadBytes()).isNull();
    }

    // --- saveRabbitMq: validation ---

    @Test
    void saveRabbitMq_throwsOnNullAggregateId() {
        assertThatThrownBy(() -> service.saveRabbitMq(null, "OrderPlaced", "events.exchange", "order.placed", Map.of()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void saveRabbitMq_throwsOnNullEventType() {
        assertThatThrownBy(() -> service.saveRabbitMq(AGGREGATE_ID, null, "events.exchange", "order.placed", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");
    }

    @Test
    void saveRabbitMq_throwsOnBlankEventType() {
        assertThatThrownBy(() -> service.saveRabbitMq(AGGREGATE_ID, "  ", "events.exchange", "order.placed", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");
    }

    @Test
    void saveRabbitMq_throwsOnNullExchangeName() {
        assertThatThrownBy(() -> service.saveRabbitMq(AGGREGATE_ID, "OrderPlaced", null, "order.placed", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exchange name");
    }

    @Test
    void saveRabbitMq_throwsOnBlankExchangeName() {
        assertThatThrownBy(() -> service.saveRabbitMq(AGGREGATE_ID, "OrderPlaced", "  ", "order.placed", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exchange name");
    }

    @Test
    void saveRabbitMq_throwsOnNullRoutingKey() {
        assertThatThrownBy(() -> service.saveRabbitMq(AGGREGATE_ID, "OrderPlaced", "events.exchange", null, Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("routing key");
    }

    @Test
    void saveRabbitMq_throwsOnBlankRoutingKey() {
        assertThatThrownBy(() -> service.saveRabbitMq(AGGREGATE_ID, "OrderPlaced", "events.exchange", "  ", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("routing key");
    }

    @Test
    void saveRabbitMq_throwsOnNullPayload() {
        assertThatThrownBy(() -> service.saveRabbitMq(AGGREGATE_ID, "OrderPlaced", "events.exchange", "order.placed", null))
                .isInstanceOf(NullPointerException.class);
    }

}
