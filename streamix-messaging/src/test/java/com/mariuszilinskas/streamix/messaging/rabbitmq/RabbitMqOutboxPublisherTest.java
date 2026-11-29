package com.mariuszilinskas.streamix.messaging.rabbitmq;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.mariuszilinskas.streamix.messaging.exception.OutboxPublicationException;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;

@ExtendWith(MockitoExtension.class)
class RabbitMqOutboxPublisherTest {

    private static final UUID AGGREGATE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final long CONFIRM_TIMEOUT_MS = 1_000L;

    @Entity
    @Table(name = "test_outbox_events")
    static class TestOutboxEvent extends AbstractOutboxEvent {
        TestOutboxEvent(UUID aggregateId, String eventType, String exchangeName, String routingKey) {
            super(aggregateId, eventType, exchangeName, routingKey, JsonNodeFactory.instance.objectNode(), Instant.now());
        }
    }

    @Mock
    private RabbitTemplate rabbitTemplate;

    private RabbitMqOutboxPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new RabbitMqOutboxPublisher(rabbitTemplate, CONFIRM_TIMEOUT_MS);
    }

    private TestOutboxEvent event() {
        return new TestOutboxEvent(AGGREGATE_ID, "TestEvent", "events.exchange", "some.routing.key");
    }

    @Test
    void supports_rabbitmq_returnsTrue() {
        assertThat(publisher.supports(OutboxDestination.RABBITMQ)).isTrue();
    }

    @Test
    void supports_kafka_returnsFalse() {
        assertThat(publisher.supports(OutboxDestination.KAFKA)).isFalse();
    }

    @Test
    void publish_brokerAcknowledges_completesNormally() throws Exception {
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        assertThatNoException().isThrownBy(() -> publisher.publish(event()));
    }

    @Test
    void publish_brokerNacks_throwsOutboxPublicationException() {
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(false, "queue not found"));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        assertThatThrownBy(() -> publisher.publish(event()))
                .isInstanceOf(OutboxPublicationException.class)
                .hasMessageContaining("nacked");
    }

    @Test
    void publish_confirmTimesOut_throwsOutboxPublicationException() {
        RabbitMqOutboxPublisher shortTimeoutPublisher =
                new RabbitMqOutboxPublisher(rabbitTemplate, 50L);

        doAnswer(invocation -> null)
                .when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        assertThatThrownBy(() -> shortTimeoutPublisher.publish(event()))
                .isInstanceOf(OutboxPublicationException.class)
                .hasMessageContaining("timed out");
    }

    @Test
    void publish_usesEventExchangeNameAndRoutingKey() throws Exception {
        TestOutboxEvent event = new TestOutboxEvent(AGGREGATE_ID, "TestEvent", "override.exchange", "my.routing.key");
        doAnswer(invocation -> {
            assertThat(invocation.getArgument(0, String.class)).isEqualTo("override.exchange");
            assertThat(invocation.getArgument(1, String.class)).isEqualTo("my.routing.key");
            invocation.getArgument(3, CorrelationData.class).getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        assertThatNoException().isThrownBy(() -> publisher.publish(event));
    }

    @Test
    void publish_unroutableMessage_throwsOutboxPublicationException() {
        doAnswer(invocation -> {
            Message msg = invocation.getArgument(2);
            CorrelationData correlation = invocation.getArgument(3);
            correlation.setReturned(new ReturnedMessage(msg, 312, "NO_ROUTE", "events.exchange", "some.routing.key"));
            correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        assertThatThrownBy(() -> publisher.publish(event()))
                .isInstanceOf(OutboxPublicationException.class)
                .hasMessageContaining("unroutable");
    }

    @Test
    void publish_interrupted_throwsOutboxPublicationException() {
        doAnswer(invocation -> null)
                .when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        Thread.currentThread().interrupt();

        try {
            assertThatThrownBy(() -> publisher.publish(event()))
                    .isInstanceOf(OutboxPublicationException.class);
        } finally {
            Thread.interrupted(); // clear the flag re-set by the publisher
        }
    }

    @Test
    void constructor_invalidConfirmTimeout_throwsException() {
        assertThatThrownBy(() -> new RabbitMqOutboxPublisher(rabbitTemplate, 0L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RabbitMqOutboxPublisher(rabbitTemplate, -1L))
                .isInstanceOf(IllegalArgumentException.class);
    }

}
