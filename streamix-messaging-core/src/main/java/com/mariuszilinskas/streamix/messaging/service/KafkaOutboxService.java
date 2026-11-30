package com.mariuszilinskas.streamix.messaging.service;

import java.util.UUID;

public interface KafkaOutboxService {

    void save(UUID aggregateId, String eventType, String topic, Object payload);

}
