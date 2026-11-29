package com.mariuszilinskas.streamix.messaging.properties;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "streamix.outbox.relay.rabbitmq")
@Validated
public record OutboxRelayRabbitMqProperties(
        @DefaultValue("5000")
        @Min(value = 1, message = "confirmTimeoutMs must be at least 1")
        long confirmTimeoutMs
) {}
