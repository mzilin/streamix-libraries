package com.mariuszilinskas.streamix.messaging.kafka;

import com.mariuszilinskas.streamix.messaging.exception.OutboxPublicationException;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import com.mariuszilinskas.streamix.messaging.publisher.OutboxPublisher;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class KafkaOutboxPublisher implements OutboxPublisher {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final long publishTimeoutMs;

    public KafkaOutboxPublisher(KafkaTemplate<String, byte[]> kafkaTemplate, long publishTimeoutMs) {
        this.kafkaTemplate = kafkaTemplate;

        if (publishTimeoutMs <= 0) {
            throw new IllegalArgumentException("publishTimeoutMs must be greater than zero");
        }

        this.publishTimeoutMs = publishTimeoutMs;
    }

    @Override
    public boolean supports(OutboxDestination destination) {
        return destination == OutboxDestination.KAFKA;
    }

    @Override
    public void publish(AbstractOutboxEvent event) throws Exception {
        try {
            kafkaTemplate.send(event.getTopic(), event.getAggregateId().toString(), event.getPayloadBytes())
                    .get(publishTimeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            throw new OutboxPublicationException(
                    "Kafka publish timed out for outbox event [id: " + event.getId() + "]", ex
            );
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            throw new OutboxPublicationException(
                    "Kafka publication failed for outbox event [id: " + event.getId() + "]: " + cause.getMessage(),
                    cause
            );
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new OutboxPublicationException(
                    "Interrupted while awaiting Kafka acknowledgement for outbox event [id: " + event.getId() + "]",
                    ex
            );
        }
    }

}
