
package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.ByteBuffer;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@RequiredArgsConstructor
public abstract class AbstractOutboxService<T extends AbstractOutboxEvent> implements OutboxService {

    private static final byte CONFLUENT_MAGIC_BYTE = 0;
    private static final int CONFLUENT_HEADER_SIZE = 5;

    private final OutboxEventRepositoryBase<T> repository;
    private final ObjectMapper objectMapper;
    private final KafkaAvroSerializer kafkaAvroSerializer;
    private final Clock clock;

    protected abstract T createKafkaEvent(
            UUID aggregateId,
            String eventType,
            String topic,
            byte[] payloadBytes,
            JsonNode payloadJson,
            Integer schemaId,
            Instant createdAt
    );

    protected abstract T createRabbitMqEvent(
            UUID aggregateId,
            String eventType,
            String exchangeName,
            String routingKey,
            JsonNode payloadJson,
            Instant createdAt
    );

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveKafka(
            UUID aggregateId,
            String eventType,
            String topic,
            Object payload
    ) {
        validateCommonFields(aggregateId, eventType);
        requireNotBlank(topic, "Kafka topic");
        Objects.requireNonNull(payload, "payload");

        byte[] payloadBytes = kafkaAvroSerializer.serialize(topic, payload);
        JsonNode payloadJson = objectMapper.valueToTree(payload);

        int schemaId = extractSchemaId(payloadBytes);

        T event = createKafkaEvent(
                aggregateId,
                eventType,
                topic,
                payloadBytes,
                payloadJson,
                schemaId,
                Instant.now(clock)
        );

        repository.save(event);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveRabbitMq(
            UUID aggregateId,
            String eventType,
            String exchangeName,
            String routingKey,
            Object payload
    ) {
        validateCommonFields(aggregateId, eventType);
        requireNotBlank(exchangeName, "RabbitMQ exchange name");
        requireNotBlank(routingKey, "RabbitMQ routing key");
        Objects.requireNonNull(payload, "payload");

        JsonNode payloadJson = objectMapper.valueToTree(payload);

        T event = createRabbitMqEvent(
                aggregateId,
                eventType,
                exchangeName,
                routingKey,
                payloadJson,
                Instant.now(clock)
        );

        repository.save(event);
    }

    private int extractSchemaId(byte[] payloadBytes) {
        if (payloadBytes.length < CONFLUENT_HEADER_SIZE || payloadBytes[0] != CONFLUENT_MAGIC_BYTE) {
            throw new IllegalStateException("Invalid Confluent Avro wire-format payload");
        }

        return ByteBuffer.wrap(payloadBytes, 1, Integer.BYTES).getInt();
    }

    private void validateCommonFields(UUID aggregateId, String eventType) {
        Objects.requireNonNull(aggregateId, "aggregateId");
        requireNotBlank(eventType, "eventType");
    }

    private void requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
    }

}
