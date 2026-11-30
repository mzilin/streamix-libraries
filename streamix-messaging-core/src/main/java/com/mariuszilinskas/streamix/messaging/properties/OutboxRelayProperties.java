package com.mariuszilinskas.streamix.messaging.properties;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "streamix.outbox.relay")
@Validated
public record OutboxRelayProperties(
        @DefaultValue("50")
        @Min(value = 1, message = "batchSize must be at least 1")
        int batchSize,

        @DefaultValue("10")
        @Min(value = 1, message = "maxAttempts must be at least 1")
        int maxAttempts,

        @DefaultValue("5000")
        @Min(value = 1, message = "baseBackoffMs must be at least 1")
        long baseBackoffMs,

        @DefaultValue("160000")
        @Min(value = 1, message = "maxBackoffMs must be at least 1")
        long maxBackoffMs,

        @DefaultValue("30000")
        @Min(value = 1, message = "leaseDurationMs must be at least 1")
        long leaseDurationMs
) {
    public OutboxRelayProperties {
        if (maxBackoffMs < baseBackoffMs) {
            throw new IllegalArgumentException(
                    "maxBackoffMs must be greater than or equal to baseBackoffMs"
            );
        }
    }
}
