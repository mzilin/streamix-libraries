package com.mariuszilinskas.streamix.messaging.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass({RabbitTemplate.class, ObjectMapper.class})
@ConditionalOnProperty(prefix = "streamix.messaging.rabbitmq.listener", name = "enabled", havingValue = "true", matchIfMissing = false)
public class StreamixRabbitMqListenerAutoConfiguration {

    /**
     * Registers a JSON message converter for RabbitMQ listeners. Spring Boot's RabbitMQ
     * auto-configuration automatically applies a MessageConverter bean to the listener container
     * factory, so no RabbitTemplateCustomizer is required.
     */
    @Bean
    @ConditionalOnMissingBean(MessageConverter.class)
    public MessageConverter rabbitMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

}
