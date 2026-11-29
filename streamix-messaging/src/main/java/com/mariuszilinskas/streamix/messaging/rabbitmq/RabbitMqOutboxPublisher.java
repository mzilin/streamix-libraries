package com.mariuszilinskas.streamix.messaging.rabbitmq;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.exception.OutboxPublicationException;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import com.mariuszilinskas.streamix.messaging.publisher.OutboxPublisher;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class RabbitMqOutboxPublisher implements OutboxPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final long confirmTimeoutMs;

    public RabbitMqOutboxPublisher(
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper,
            long confirmTimeoutMs
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;

        if (confirmTimeoutMs <= 0) {
            throw new IllegalArgumentException("confirmTimeoutMs must be greater than zero");
        }

        this.confirmTimeoutMs = confirmTimeoutMs;
    }

    @Override
    public boolean supports(OutboxDestination destination) {
        return destination == OutboxDestination.RABBITMQ;
    }

    @Override
    public void publish(AbstractOutboxEvent event) throws Exception {
        byte[] body;
        try {
            body = objectMapper.writeValueAsBytes(event.getPayloadJson());
        } catch (JsonProcessingException ex) {
            throw new OutboxPublicationException(
                    "Failed to serialize payload for outbox event [id: " + event.getId() + "]", ex
            );
        }

        Message message = MessageBuilder
                .withBody(body)
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .build();

        CorrelationData correlation = new CorrelationData(event.getId().toString());
        rabbitTemplate.send(event.getExchangeName(), event.getRoutingKey(), message, correlation);

        try {
            CorrelationData.Confirm confirm = correlation.getFuture().get(confirmTimeoutMs, TimeUnit.MILLISECONDS);

            if (!confirm.ack()) {
                throw new OutboxPublicationException(
                        "RabbitMQ nacked outbox event [id: " + event.getId() + "]: " + confirm.reason()
                );
            }

            ReturnedMessage returned = correlation.getReturned();
            if (returned != null) {
                throw new OutboxPublicationException(
                        "RabbitMQ returned unroutable message for outbox event [id: " + event.getId()
                                + "], replyCode: " + returned.getReplyCode()
                                + ", replyText: " + returned.getReplyText()
                );
            }
        } catch (TimeoutException ex) {
            throw new OutboxPublicationException(
                    "RabbitMQ confirm timed out for outbox event [id: " + event.getId() + "]", ex
            );
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new OutboxPublicationException(
                    "Interrupted while awaiting RabbitMQ confirmation for outbox event [id: " + event.getId() + "]",
                    ex
            );
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            throw new OutboxPublicationException(
                    "Failed to publish outbox event to RabbitMQ [id: " + event.getId() + "]", cause
            );
        }
    }

}