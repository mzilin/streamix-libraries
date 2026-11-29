
package com.mariuszilinskas.streamix.messaging.config;

import com.mariuszilinskas.streamix.messaging.properties.OutboxRelayProperties;
import com.mariuszilinskas.streamix.messaging.relay.OutboxRetryPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class StreamixOutboxAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(StreamixOutboxAutoConfiguration.class));

    @Test
    void registersOutboxRelayProperties_withDefaults() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(OutboxRelayProperties.class);

            OutboxRelayProperties props = context.getBean(OutboxRelayProperties.class);

            assertThat(props.batchSize()).isEqualTo(50);
            assertThat(props.maxAttempts()).isEqualTo(10);
            assertThat(props.baseBackoffMs()).isEqualTo(5_000L);
            assertThat(props.maxBackoffMs()).isEqualTo(160_000L);
            assertThat(props.publishTimeoutMs()).isEqualTo(10_000L);
            assertThat(props.leaseDurationMs()).isEqualTo(30_000L);
        });
    }

    @Test
    void registersOutboxRelayProperties_withCustomValues() {
        contextRunner
                .withPropertyValues(
                        "outbox.relay.batch-size=25",
                        "outbox.relay.max-attempts=5",
                        "outbox.relay.lease-duration-ms=60000"
                )
                .run(context -> {
                    OutboxRelayProperties props =
                            context.getBean(OutboxRelayProperties.class);

                    assertThat(props.batchSize()).isEqualTo(25);
                    assertThat(props.maxAttempts()).isEqualTo(5);
                    assertThat(props.leaseDurationMs()).isEqualTo(60_000L);
                });
    }

    @Test
    void registersOutboxRetryPolicy() {
        contextRunner.run(context ->
                assertThat(context).hasSingleBean(OutboxRetryPolicy.class)
        );
    }

    @Test
    void allowsCustomOutboxRetryPolicyToTakePrecedence() {
        OutboxRetryPolicy custom = new OutboxRetryPolicy(1_000L, 10_000L);

        contextRunner
                .withBean(OutboxRetryPolicy.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(OutboxRetryPolicy.class);
                    assertThat(context.getBean(OutboxRetryPolicy.class)).isSameAs(custom);
                });
    }

    @Test
    void registersDefaultClockWithUtcTimezone() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(Clock.class);

            Clock clock = context.getBean(Clock.class);

            assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
        });
    }

    @Test
    void allowsCustomClockToTakePrecedence() {
        Instant fixedInstant = Instant.parse("2026-01-15T10:30:00Z");
        Clock custom = Clock.fixed(fixedInstant, ZoneOffset.UTC);

        contextRunner
                .withBean(Clock.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(Clock.class);
                    assertThat(context.getBean(Clock.class)).isSameAs(custom);
                    assertThat(context.getBean(Clock.class).instant())
                            .isEqualTo(fixedInstant);
                });
    }

}
