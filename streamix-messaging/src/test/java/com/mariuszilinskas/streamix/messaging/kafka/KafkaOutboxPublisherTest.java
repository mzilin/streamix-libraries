package com.mariuszilinskas.streamix.messaging.kafka;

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
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaOutboxPublisherTest {

    private static final UUID AGGREGATE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final byte[] AVRO_BYTES = {0x00, 0x00, 0x00, 0x00, 0x01, 0x06, 0x62, 0x6f, 0x62};

    @Entity
    @Table(name = "test_outbox_events")
    static class TestOutboxEvent extends AbstractOutboxEvent {
        TestOutboxEvent(UUID aggregateId, String eventType, String topic, byte[] payloadBytes) {
            super(aggregateId, eventType, topic, payloadBytes, JsonNodeFactory.instance.objectNode(), null, Instant.now());
        }
    }

    @Mock
    private KafkaTemplate<String, byte[]> kafkaTemplate;

    private KafkaOutboxPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new KafkaOutboxPublisher(kafkaTemplate, 5_000L);
    }

    private TestOutboxEvent event() {
        return new TestOutboxEvent(AGGREGATE_ID, "TestEvent", "some.topic", AVRO_BYTES);
    }

    @Test
    void supports_kafka_returnsTrue() {
        assertThat(publisher.supports(OutboxDestination.KAFKA)).isTrue();
    }

    @Test
    void supports_rabbitmq_returnsFalse() {
        assertThat(publisher.supports(OutboxDestination.RABBITMQ)).isFalse();
    }

    @Test
    void publish_brokerAcknowledges_completesNormally() throws Exception {
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, byte[]>> future =
                CompletableFuture.completedFuture(mock(SendResult.class));
        when(kafkaTemplate.send(anyString(), anyString(), any(byte[].class))).thenReturn(future);

        assertThatNoException().isThrownBy(() -> publisher.publish(event()));
    }

    @Test
    void publish_brokerFails_throwsOutboxPublicationException() {
        CompletableFuture<SendResult<String, byte[]>> future = new CompletableFuture<>();
        future.completeExceptionally(new RuntimeException("broker unavailable"));
        when(kafkaTemplate.send(anyString(), anyString(), any(byte[].class))).thenReturn(future);

        assertThatThrownBy(() -> publisher.publish(event()))
                .isInstanceOf(OutboxPublicationException.class)
                .hasMessageContaining("broker unavailable");
    }

    @Test
    void publish_usesTopicAndAggregateIdAsKey() throws Exception {
        TestOutboxEvent event = event();
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, byte[]>> future =
                CompletableFuture.completedFuture(mock(SendResult.class));
        when(kafkaTemplate.send(anyString(), anyString(), any(byte[].class))).thenReturn(future);

        publisher.publish(event);

        verify(kafkaTemplate).send(eq(event.getTopic()), eq(event.getAggregateId().toString()), eq(event.getPayloadBytes()));
    }

    @Test
    void publish_sendsRawBytesUnchanged() throws Exception {
        TestOutboxEvent event = event();
        byte[] originalPayload = event.getPayloadBytes();
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, byte[]>> future =
                CompletableFuture.completedFuture(mock(SendResult.class));
        when(kafkaTemplate.send(anyString(), anyString(), any(byte[].class))).thenReturn(future);

        publisher.publish(event);

        verify(kafkaTemplate).send(anyString(), anyString(), eq(originalPayload));
    }

    @Test
    void publish_timesOut_throwsOutboxPublicationException() {
        KafkaOutboxPublisher shortTimeoutPublisher = new KafkaOutboxPublisher(kafkaTemplate, 1L);
        CompletableFuture<SendResult<String, byte[]>> future = new CompletableFuture<>();
        when(kafkaTemplate.send(anyString(), anyString(), any(byte[].class))).thenReturn(future);

        assertThatThrownBy(() -> shortTimeoutPublisher.publish(event()))
                .isInstanceOf(OutboxPublicationException.class)
                .hasMessageContaining("timed out");
    }

    @Test
    void publish_interrupted_throwsOutboxPublicationException() {
        CompletableFuture<SendResult<String, byte[]>> future = new CompletableFuture<>();
        when(kafkaTemplate.send(anyString(), anyString(), any(byte[].class))).thenReturn(future);
        Thread.currentThread().interrupt();

        try {
            assertThatThrownBy(() -> publisher.publish(event()))
                    .isInstanceOf(OutboxPublicationException.class);
        } finally {
            Thread.interrupted(); // clear the flag re-set by the publisher
        }
    }

}
