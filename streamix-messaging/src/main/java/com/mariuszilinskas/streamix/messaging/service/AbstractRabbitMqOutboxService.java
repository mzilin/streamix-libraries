package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

public abstract class AbstractRabbitMqOutboxService<T extends AbstractOutboxEvent>
        extends AbstractOutboxEventService<T> implements RabbitMqOutboxService {

    private final ObjectMapper objectMapper;

    protected AbstractRabbitMqOutboxService(
            OutboxEventRepositoryBase<T> repository,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        super(repository, clock);
        this.objectMapper = objectMapper;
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
