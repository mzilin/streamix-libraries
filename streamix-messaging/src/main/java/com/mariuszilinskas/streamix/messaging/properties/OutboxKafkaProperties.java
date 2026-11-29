package com.mariuszilinskas.streamix.messaging.properties;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "outbox.relay.kafka")
@Validated
public record OutboxKafkaProperties(
        @DefaultValue("10000")
        @Min(value = 1, message = "publishTimeoutMs must be at least 1")
        long publishTimeoutMs
) {}
