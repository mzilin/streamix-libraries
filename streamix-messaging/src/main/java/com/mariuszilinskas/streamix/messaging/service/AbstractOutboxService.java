package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public abstract class AbstractOutboxService<T extends AbstractOutboxEvent>
        extends AbstractOutboxEventService<T> implements OutboxService {

    private final ObjectMapper objectMapper;
    private final KafkaAvroSerializer kafkaAvroSerializer;

    protected AbstractOutboxService(
            OutboxEventRepositoryBase<T> repository,
            ObjectMapper objectMapper,
            KafkaAvroSerializer kafkaAvroSerializer,
            Clock clock
    ) {
        super(repository, clock);
        this.objectMapper = objectMapper;
        this.kafkaAvroSerializer = Objects.requireNonNull(
                kafkaAvroSerializer,
                "kafkaAvroSerializer"
        );
    }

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
    public void save(UUID aggregateId, String eventType, String topic, Object payload) {
        validateCommonFields(aggregateId, eventType);
        requireNotBlank(topic, "Kafka topic");

        byte[] payloadBytes = Objects.requireNonNull(
                kafkaAvroSerializer.serialize(topic, payload),
                "Kafka Avro serializer returned null"
        );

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
    public void save(
            UUID aggregateId,
            String eventType,
            String exchangeName,
            String routingKey,
            Object payload
    ) {
        validateCommonFields(aggregateId, eventType);
        requireNotBlank(exchangeName, "RabbitMQ exchange name");
        requireNotBlank(routingKey, "RabbitMQ routing key");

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
        if (payloadBytes.length < 5 || payloadBytes[0] != 0) {
            throw new IllegalStateException("Invalid Confluent Avro wire-format payload");
        }

        return java.nio.ByteBuffer.wrap(payloadBytes, 1, Integer.BYTES).getInt();
    }

}
