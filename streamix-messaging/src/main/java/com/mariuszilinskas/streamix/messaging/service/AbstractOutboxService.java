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
        extends AbstractKafkaOutboxService<T>
        implements OutboxService {

    private final OutboxEventRepositoryBase<T> repository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    protected AbstractOutboxService(
            OutboxEventRepositoryBase<T> repository,
            ObjectMapper objectMapper,
            KafkaAvroSerializer kafkaAvroSerializer,
            Clock clock
    ) {
        super(repository, objectMapper, kafkaAvroSerializer, clock);
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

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

}
