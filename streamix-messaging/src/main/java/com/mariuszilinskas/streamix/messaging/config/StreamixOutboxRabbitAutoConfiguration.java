package com.mariuszilinskas.streamix.messaging.config;

import com.mariuszilinskas.streamix.messaging.properties.OutboxRabbitMqProperties;
import com.mariuszilinskas.streamix.messaging.rabbitmq.RabbitMqOutboxPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@Slf4j
@AutoConfiguration(after = StreamixOutboxAutoConfiguration.class)
@EnableConfigurationProperties(OutboxRabbitMqProperties.class)
@ConditionalOnClass(RabbitTemplate.class)
public class StreamixOutboxRabbitAutoConfiguration {

    @Bean("outboxRabbitTemplate")
    @ConditionalOnBean(ConnectionFactory.class)
    @ConditionalOnMissingBean(name = "outboxRabbitTemplate")
    public RabbitTemplate outboxRabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMandatory(true);
        return template;
    }

    @Bean
    @ConditionalOnBean(name = "outboxRabbitTemplate")
    @ConditionalOnMissingBean(RabbitMqOutboxPublisher.class)
    public RabbitMqOutboxPublisher rabbitMqOutboxPublisher(
            @Qualifier("outboxRabbitTemplate") RabbitTemplate outboxRabbitTemplate,
            OutboxRabbitMqProperties properties
    ) {
        return new RabbitMqOutboxPublisher(
                outboxRabbitTemplate,
                properties.exchange(),
                properties.confirmTimeoutMs()
        );
    }

    @Bean("rabbitPublisherConfigurationCheck")
    @ConditionalOnBean(ConnectionFactory.class)
    @ConditionalOnMissingBean(name = "rabbitPublisherConfigurationCheck")
    public SmartInitializingSingleton rabbitPublisherConfigurationCheck(
            ConnectionFactory connectionFactory
    ) {
        return () -> {
            if (!(connectionFactory instanceof CachingConnectionFactory cachingConnectionFactory)) {
                log.warn("Cannot verify RabbitMQ publisher confirms — " +
                        "ConnectionFactory is not a CachingConnectionFactory.");
                return;
            }

            if (!cachingConnectionFactory.isPublisherConfirms()) {
                log.warn("RabbitMQ publisher confirms are not CORRELATED — " +
                        "set spring.rabbitmq.publisher-confirm-type=correlated for reliable outbox delivery.");
            }

            if (!cachingConnectionFactory.isPublisherReturns()) {
                log.warn("RabbitMQ publisher returns are disabled — " +
                        "set spring.rabbitmq.publisher-returns=true for mandatory message routing.");
            }
        };
    }

}
