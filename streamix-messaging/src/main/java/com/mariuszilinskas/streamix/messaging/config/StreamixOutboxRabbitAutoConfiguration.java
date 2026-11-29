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
        return () -> validatePublisherConfiguration(connectionFactory);
    }

    private void validatePublisherConfiguration(ConnectionFactory connectionFactory) {
        if (!(connectionFactory instanceof CachingConnectionFactory cachingConnectionFactory)) {
            log.warn("Unable to verify RabbitMQ publisher configuration.");
            return;
        }

        if (!cachingConnectionFactory.isPublisherConfirms()) {
            log.warn("RabbitMQ publisher confirms should be configured as CORRELATED.");
        }

        if (!cachingConnectionFactory.isPublisherReturns()) {
            log.warn("RabbitMQ publisher returns should be enabled.");
        }
    }

}
