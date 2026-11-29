package com.mariuszilinskas.streamix.messaging.service;

import java.util.UUID;

/**
 * Application-facing API for persisting transactional outbox events.
 */
public interface OutboxService {

    void saveKafka(
            UUID aggregateId,
            String eventType,
            String topic,
            Object payload
    );

    void saveRabbitMq(
            UUID aggregateId,
            String eventType,
            String exchangeName,
            String routingKey,
            Object payload
    );

}
