package com.mariuszilinskas.streamix.messaging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.messaging.fixtures.TestOutboxEvent;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AbstractRabbitMqOutboxServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
    private static final UUID AGGREGATE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock private OutboxEventRepositoryBase<TestOutboxEvent> repository;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private TestRabbitMqOutboxService service;

    @BeforeEach
    void setUp() {
        service = new TestRabbitMqOutboxService(repository, objectMapper, FIXED_CLOCK);
    }

    // --- Inner test infrastructure ---

    static class TestRabbitMqOutboxService extends AbstractRabbitMqOutboxService<TestOutboxEvent> {
        TestRabbitMqOutboxService(OutboxEventRepositoryBase<TestOutboxEvent> repository,
                                  ObjectMapper objectMapper,
                                  Clock clock) {
            super(repository, objectMapper, clock);
        }

        @Override
        protected TestOutboxEvent createRabbitMqEvent(UUID aggregateId, String eventType,
                String exchangeName, String routingKey, JsonNode payloadJson, Instant createdAt) {
            return new TestOutboxEvent(aggregateId, eventType, exchangeName, routingKey, payloadJson, createdAt);
        }
    }

    // --- save (RabbitMQ): happy path ---

    @Test
    void save_savesEventWithCorrectFields() {
        service.save(AGGREGATE_ID, "OrderPlaced", "events.exchange", "order.placed", Map.of("x", 1));

        ArgumentCaptor<TestOutboxEvent> captor = ArgumentCaptor.forClass(TestOutboxEvent.class);
        verify(repository).save(captor.capture());
        TestOutboxEvent saved = captor.getValue();

        assertThat(saved.getAggregateId()).isEqualTo(AGGREGATE_ID);
        assertThat(saved.getEventType()).isEqualTo("OrderPlaced");
        assertThat(saved.getDestination()).isEqualTo(OutboxDestination.RABBITMQ);
        assertThat(saved.getRoutingKey()).isEqualTo("order.placed");
        assertThat(saved.getExchangeName()).isEqualTo("events.exchange");
        assertThat(saved.getTopic()).isNull();
        assertThat(saved.getSchemaId()).isNull();
        assertThat(saved.getCreatedAt()).isEqualTo(FIXED_NOW);
    }

    @Test
    void save_storesPayloadJson_andNoBytesPayload() {
        service.save(AGGREGATE_ID, "OrderPlaced", "events.exchange", "order.placed", Map.of("key", "hello"));

        ArgumentCaptor<TestOutboxEvent> captor = ArgumentCaptor.forClass(TestOutboxEvent.class);
        verify(repository).save(captor.capture());
        TestOutboxEvent saved = captor.getValue();

        assertThat(saved.getPayloadJson()).isNotNull();
        assertThat(saved.getPayloadJson().get("key").asText()).isEqualTo("hello");
        assertThat(saved.getPayloadBytes()).isNull();
    }

    // --- save (RabbitMQ): validation ---

    @Test
    void save_throwsOnNullAggregateId() {
        assertThatThrownBy(() -> service.save(null, "OrderPlaced", "events.exchange", "order.placed", Map.of()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void save_throwsOnNullEventType() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, null, "events.exchange", "order.placed", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");
    }

    @Test
    void save_throwsOnBlankEventType() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "  ", "events.exchange", "order.placed", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");
    }

    @Test
    void save_throwsOnNullExchangeName() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "OrderPlaced", null, "order.placed", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exchange name");
    }

    @Test
    void save_throwsOnBlankExchangeName() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "OrderPlaced", "  ", "order.placed", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exchange name");
    }

    @Test
    void save_throwsOnNullRoutingKey() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "OrderPlaced", "events.exchange", null, Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("routing key");
    }

    @Test
    void save_throwsOnBlankRoutingKey() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "OrderPlaced", "events.exchange", "  ", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("routing key");
    }

    @Test
    void save_throwsOnNullPayload() {
        assertThatThrownBy(() -> service.save(AGGREGATE_ID, "OrderPlaced", "events.exchange", "order.placed", null))
                .isInstanceOf(NullPointerException.class);
    }

}
