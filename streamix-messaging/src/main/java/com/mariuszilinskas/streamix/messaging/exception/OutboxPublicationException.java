package com.mariuszilinskas.streamix.messaging.exception;

import java.util.UUID;

public class OutboxPublicationException extends RuntimeException {

    public OutboxPublicationException(UUID eventId, String description) {
        super("Outbox event [id: %s]: %s".formatted(eventId, description));
    }

    public OutboxPublicationException(UUID eventId, String description, Throwable cause) {
        super("Outbox event [id: %s]: %s".formatted(eventId, description), cause);
    }

}
