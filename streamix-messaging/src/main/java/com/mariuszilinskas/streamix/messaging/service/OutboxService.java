package com.mariuszilinskas.streamix.messaging.service;

/**
 * Application-facing API for persisting transactional outbox events.
 */
public interface OutboxService extends KafkaOutboxService, RabbitMqOutboxService {}
