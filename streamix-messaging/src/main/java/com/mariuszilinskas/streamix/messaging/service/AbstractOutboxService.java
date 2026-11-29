package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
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

    protected abstract T createEvent(
            UUID aggregateId,
            String eventType,
            OutboxDestination destination,
            String topic,
            String routingKey,
            String exchangeName,
            byte[] payload,
            JsonNode payloadJson,
            Integer schemaId,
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

        byte[] serializedPayload = Objects.requireNonNull(
                kafkaAvroSerializer.serialize(topic, payload),
                "Serialized Kafka payload"
        );

        int schemaId = extractSchemaId(serializedPayload);

        T event = createEvent(
                aggregateId,
                eventType,
                OutboxDestination.KAFKA,
                topic,
                null,
                null,
                serializedPayload,
                null,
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
        requireNotBlank(routingKey, "RabbitMQ routing key");
        requireNotBlankIfPresent(exchangeName, "RabbitMQ exchange name");
        Objects.requireNonNull(payload, "payload");

        try {
            byte[] serializedPayload = objectMapper.writeValueAsBytes(payload);
            JsonNode payloadJson = objectMapper.valueToTree(payload);

            T event = createEvent(
                    aggregateId,
                    eventType,
                    OutboxDestination.RABBITMQ,
                    null,
                    routingKey,
                    exchangeName,
                    serializedPayload,
                    payloadJson,
                    null,
                    Instant.now(clock)
            );

            repository.save(event);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to serialize RabbitMQ payload", e);
        }
    }

    private int extractSchemaId(byte[] payload) {
        if (payload.length < CONFLUENT_HEADER_SIZE || payload[0] != CONFLUENT_MAGIC_BYTE) {
            throw new IllegalStateException("Invalid Confluent Avro wire-format payload");
        }

        return ByteBuffer.wrap(payload, 1, Integer.BYTES).getInt();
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

    private void requireNotBlankIfPresent(String value, String fieldName) {
        if (value != null && value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
    }

}
