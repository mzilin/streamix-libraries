package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.io.JsonEncoder;
import org.apache.avro.specific.SpecificDatumWriter;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public abstract class KafkaOutboxService<T extends AbstractOutboxEvent> extends AbstractOutboxEventService<T> {

    private static final byte CONFLUENT_MAGIC_BYTE = 0;
    private static final int CONFLUENT_HEADER_SIZE = 5;

    private final ObjectMapper objectMapper;
    private final KafkaAvroSerializer kafkaAvroSerializer;

    protected KafkaOutboxService(
            OutboxEventRepositoryBase<T> repository,
            ObjectMapper objectMapper,
            KafkaAvroSerializer kafkaAvroSerializer,
            Clock clock
    ) {
        super(repository, clock);
        this.objectMapper = objectMapper;
        this.kafkaAvroSerializer = kafkaAvroSerializer;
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

    @Transactional(propagation = Propagation.MANDATORY)
    public void save(UUID aggregateId, String eventType, String topic, Object payload) {
        validateCommonFields(aggregateId, eventType);
        requireNotBlank(topic, "Kafka topic");
        Objects.requireNonNull(payload, "payload");

        byte[] payloadBytes = Objects.requireNonNull(
                kafkaAvroSerializer.serialize(topic, payload),
                "Kafka Avro serializer returned null"
        );

        JsonNode payloadJson = toJsonNode(payload);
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

    private JsonNode toJsonNode(Object payload) {
        if (payload instanceof SpecificRecord record) {
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                JsonEncoder encoder = EncoderFactory.get().jsonEncoder(record.getSchema(), out);
                new SpecificDatumWriter<>(record.getSchema()).write(record, encoder);
                encoder.flush();
                return objectMapper.readTree(out.toByteArray());
            } catch (IOException e) {
                throw new IllegalStateException("Failed to convert Avro record to JSON", e);
            }
        }
        return objectMapper.valueToTree(payload);
    }

    private int extractSchemaId(byte[] payloadBytes) {
        if (payloadBytes.length < CONFLUENT_HEADER_SIZE || payloadBytes[0] != CONFLUENT_MAGIC_BYTE) {
            throw new IllegalStateException("Invalid Confluent Avro wire-format payload");
        }

        return ByteBuffer.wrap(payloadBytes, 1, Integer.BYTES).getInt();
    }

}