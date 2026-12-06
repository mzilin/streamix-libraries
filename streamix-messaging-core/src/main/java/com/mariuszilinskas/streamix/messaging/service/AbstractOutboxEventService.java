package com.mariuszilinskas.streamix.messaging.service;

import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

@RequiredArgsConstructor
public abstract class AbstractOutboxEventService<T extends AbstractOutboxEvent> {

    protected final OutboxEventRepositoryBase<T> repository;
    protected final Clock clock;

    protected void validateCommonFields(UUID aggregateId, String eventType) {
        Objects.requireNonNull(aggregateId, "aggregateId");
        requireNotBlank(eventType, "eventType");
    }

    protected void requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
    }

}