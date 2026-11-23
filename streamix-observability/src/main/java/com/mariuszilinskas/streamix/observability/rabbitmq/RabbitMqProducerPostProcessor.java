package com.mariuszilinskas.streamix.observability.rabbitmq;

import com.mariuszilinskas.streamix.observability.context.LogContext;
import com.mariuszilinskas.streamix.web.constant.Headers;
import org.jspecify.annotations.NonNull;
import org.slf4j.MDC;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;

public final class RabbitMqProducerPostProcessor implements MessagePostProcessor {

    @Override
    @NonNull
    public Message postProcessMessage(@NonNull Message message) throws AmqpException {
        String correlationId = MDC.get(LogContext.MDC_CORRELATION_ID);
        String userId = MDC.get(LogContext.MDC_USER_ID);

        if (correlationId != null) {
            message.getMessageProperties().setHeader(Headers.CORRELATION_ID_HEADER, correlationId);
        }
        if (userId != null) {
            message.getMessageProperties().setHeader(Headers.USER_ID_HEADER, userId);
        }

        return message;
    }
}
