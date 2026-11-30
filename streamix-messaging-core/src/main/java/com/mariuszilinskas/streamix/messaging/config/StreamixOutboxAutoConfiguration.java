package com.mariuszilinskas.streamix.messaging.config;

import com.mariuszilinskas.streamix.messaging.properties.OutboxRelayProperties;
import com.mariuszilinskas.streamix.messaging.relay.OutboxRetryPolicy;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

@AutoConfiguration
@EnableConfigurationProperties(OutboxRelayProperties.class)
public class StreamixOutboxAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(OutboxRetryPolicy.class)
    public OutboxRetryPolicy outboxRetryPolicy(OutboxRelayProperties properties) {
        return new OutboxRetryPolicy(properties.baseBackoffMs(), properties.maxBackoffMs());
    }

    @Bean
    @ConditionalOnMissingBean(Clock.class)
    public Clock clock() {
        return Clock.systemUTC();
    }

}