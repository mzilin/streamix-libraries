package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.fixtures.TestOutboxEvent;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AbstractKafkaOutboxServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
    private static final UUID AGGREGATE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock private OutboxEventRepositoryBase<TestOutboxEvent> repository;
    @Mock private KafkaAvroSerializer kafkaAvroSerializer;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private TestKafkaOutboxService service;

    @BeforeEach
    void setUp() {
        service = new TestKafkaOutboxService(repository, objectMapper, kafkaAvroSerializer, FIXED_CLOCK);
    }

    // --- Inner test infrastructure ---

    static class TestKafkaOutboxService extends AbstractKafkaOutboxService<TestOutboxEvent> {
        TestKafkaOutboxService(OutboxEventRepositoryBase<TestOutboxEvent> repository,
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
    }

    private static byte[] confluentPayload(int schemaId) {
        byte[] bytes = new byte[6];
        bytes[0] = 0;
        ByteBuffer.wrap(bytes, 1, Integer.BYTES).putInt(schemaId);
        return bytes;
    }

    // --- save (Kafka): happy path ---

    @Test
    void save_savesEventWithCorrectFields() {
        byte[] wireBytes = confluentPayload(42);
        when(kafkaAvroSerializer.serialize("user.topic", "data")).thenReturn(wireBytes);

        service.save(AGGREGATE_ID, "UserRegistered", "user.topic", "data");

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

    // --- save (Kafka): validation ---

    @Test
    void save_throwsOnNullAggregateId() {
        assertThatThrownBy(() -> service.save(null, "UserRegistered", "user.topic", "data"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void save_throwsOnNullEventType() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, null, "user.topic", "data"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");
    }

    @Test
    void save_throwsOnBlankEventType() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "  ", "user.topic", "data"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");
    }

    @Test
    void save_throwsOnNullTopic() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "UserRegistered", null, "data"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Kafka topic");
    }

    @Test
    void save_throwsOnBlankTopic() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "UserRegistered", "  ", "data"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Kafka topic");
    }

    @Test
    void save_throwsOnNullPayload() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "UserRegistered", "user.topic", null))
                .isInstanceOf(NullPointerException.class);
    }

    // --- save (Kafka): Confluent wire format ---

    @Test
    void save_throwsWhenSerializerReturnsNull() {
        when(kafkaAvroSerializer.serialize(any(), any())).thenReturn(null);
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "UserRegistered", "user.topic", "data"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void save_throwsOnTooShortPayload() {
        when(kafkaAvroSerializer.serialize(any(), any())).thenReturn(new byte[4]);
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "UserRegistered", "user.topic", "data"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid Confluent Avro wire-format payload");
    }

    @Test
    void save_throwsOnInvalidMagicByte() {
        byte[] badMagic = confluentPayload(1);
        badMagic[0] = 0x01;
        when(kafkaAvroSerializer.serialize(any(), any())).thenReturn(badMagic);
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "UserRegistered", "user.topic", "data"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid Confluent Avro wire-format payload");
    }

    @Test
    void save_extractsSchemaIdFromConfluentWireFormat() {
        when(kafkaAvroSerializer.serialize(any(), any())).thenReturn(confluentPayload(999));

        service.save(AGGREGATE_ID, "UserRegistered", "user.topic", "data");

        ArgumentCaptor<TestOutboxEvent> captor = ArgumentCaptor.forClass(TestOutboxEvent.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getSchemaId()).isEqualTo(999);
    }

}
