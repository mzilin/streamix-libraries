package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.ByteBuffer;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public abstract class AbstractKafkaOutboxService<T extends AbstractOutboxEvent>
        extends AbstractOutboxEventService<T> implements KafkaOutboxService {

    private static final byte CONFLUENT_MAGIC_BYTE = 0;
    private static final int CONFLUENT_HEADER_SIZE = 5;

    private final ObjectMapper objectMapper;
    private final KafkaAvroSerializer kafkaAvroSerializer;

    protected AbstractKafkaOutboxService(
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

    private int extractSchemaId(byte[] payloadBytes) {
        if (payloadBytes.length < CONFLUENT_HEADER_SIZE || payloadBytes[0] != CONFLUENT_MAGIC_BYTE) {
            throw new IllegalStateException("Invalid Confluent Avro wire-format payload");
        }

        return ByteBuffer.wrap(payloadBytes, 1, Integer.BYTES).getInt();
    }

}
