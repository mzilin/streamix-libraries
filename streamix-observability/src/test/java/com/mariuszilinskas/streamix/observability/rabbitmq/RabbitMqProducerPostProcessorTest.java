package com.mariuszilinskas.streamix.observability.rabbitmq;

import com.mariuszilinskas.streamix.observability.context.LogContext;
import com.mariuszilinskas.streamix.web.constant.Headers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import static org.assertj.core.api.Assertions.assertThat;

class RabbitMqProducerPostProcessorTest {

    private final RabbitMqProducerPostProcessor postProcessor = new RabbitMqProducerPostProcessor();

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void writesMdcValuesToMessageHeaders() {
        MDC.put(LogContext.MDC_CORRELATION_ID, "a1b2c3d4-e5f6-7890-abcd-ef1234567890");
        MDC.put(LogContext.MDC_USER_ID, "user-3");

        Message message = new Message(new byte[0], new MessageProperties());
        Message processed = postProcessor.postProcessMessage(message);

        String correlationHeader = processed.getMessageProperties()
                .getHeader(Headers.CORRELATION_ID_HEADER);
        String userIdHeader = processed.getMessageProperties().getHeader(Headers.USER_ID_HEADER);

        assertThat(correlationHeader).isEqualTo("a1b2c3d4-e5f6-7890-abcd-ef1234567890");
        assertThat(userIdHeader).isEqualTo("user-3");
    }

    @Test
    void doesNotAddHeadersWhenMdcIsEmpty() {
        Message message = new Message(new byte[0], new MessageProperties());
        Message processed = postProcessor.postProcessMessage(message);

        String correlationHeader = processed.getMessageProperties()
                .getHeader(Headers.CORRELATION_ID_HEADER);
        String userIdHeader = processed.getMessageProperties().getHeader(Headers.USER_ID_HEADER);

        assertThat(correlationHeader).isNull();
        assertThat(userIdHeader).isNull();
    }

    @Test
    void returnsOriginalMessageInstance() {
        MDC.put(LogContext.MDC_CORRELATION_ID, "a1b2c3d4-e5f6-7890-abcd-ef1234567890");
        Message message = new Message(new byte[0], new MessageProperties());

        assertThat(postProcessor.postProcessMessage(message)).isSameAs(message);
    }
}
