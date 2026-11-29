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
            throw new OutboxPublicationException(event.getId(), "Kafka publish timed out", ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            throw new OutboxPublicationException(event.getId(), "Kafka publish failed: " + cause.getMessage(), cause);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new OutboxPublicationException(event.getId(), "interrupted while awaiting Kafka acknowledgement", ex);
        }
    }

}
