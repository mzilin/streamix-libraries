package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.fixtures.TestOutboxEvent;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.ByteBuffer;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AbstractOutboxServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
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

    // --- Smoke: Kafka save delegates to repository ---

    @Test
    void save_kafka_delegatesToRepository() {
        byte[] wireBytes = new byte[6];
        wireBytes[0] = 0;
        ByteBuffer.wrap(wireBytes, 1, Integer.BYTES).putInt(1);
        when(kafkaAvroSerializer.serialize("user.topic", "data")).thenReturn(wireBytes);

        service.save(AGGREGATE_ID, "UserRegistered", "user.topic", "data");

        verify(repository).save(org.mockito.ArgumentMatchers.any());
    }

    // --- Smoke: RabbitMQ save delegates to repository ---

    @Test
    void save_rabbitMq_delegatesToRepository() {
        service.save(AGGREGATE_ID, "OrderPlaced", "events.exchange", "order.placed", Map.of("x", 1));

        verify(repository).save(org.mockito.ArgumentMatchers.any());
    }

}
