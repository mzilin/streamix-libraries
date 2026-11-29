package com.mariuszilinskas.streamix.messaging.config;

import com.mariuszilinskas.streamix.messaging.metrics.OutboxMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class StreamixOutboxMetricsAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    StreamixOutboxAutoConfiguration.class,
                    StreamixOutboxMetricsAutoConfiguration.class
            ));

    @Test
    void registersOutboxMetrics_whenMicrometerIsPresent() {
        contextRunner
                .withBean(SimpleMeterRegistry.class)
                .run(context -> assertThat(context).hasSingleBean(OutboxMetrics.class));
    }

    @Test
    void doesNotRegisterOutboxMetrics_whenMicrometerIsAbsent() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(OutboxMetrics.class));
    }

    @Test
    void allowsCustomOutboxMetricsToTakePrecedence() {
        contextRunner
                .withBean(SimpleMeterRegistry.class)
                .withBean(OutboxMetrics.class, () -> new OutboxMetrics(new SimpleMeterRegistry()))
                .run(context -> assertThat(context).hasSingleBean(OutboxMetrics.class));
    }

}
