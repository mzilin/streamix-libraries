package com.mariuszilinskas.streamix.messaging.service;

import java.util.UUID;

public interface RabbitMqOutboxService {

    void save(UUID aggregateId, String eventType, String exchangeName, String routingKey, Object payload);

}
