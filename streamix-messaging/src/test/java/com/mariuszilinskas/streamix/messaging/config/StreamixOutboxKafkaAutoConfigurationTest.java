package com.mariuszilinskas.streamix.messaging.config;

import com.mariuszilinskas.streamix.messaging.kafka.KafkaOutboxPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.core.KafkaTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class StreamixOutboxKafkaAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    StreamixOutboxAutoConfiguration.class,
                    StreamixOutboxKafkaAutoConfiguration.class
            ));

    @Test
    @SuppressWarnings("unchecked")
    void registersKafkaOutboxPublisher_whenOutboxKafkaTemplatePresent() {
        contextRunner
                .withBean("outboxKafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .run(context -> assertThat(context).hasSingleBean(KafkaOutboxPublisher.class));
    }

    @Test
    void doesNotRegisterKafkaOutboxPublisher_whenOutboxKafkaTemplateAbsent() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(KafkaOutboxPublisher.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void allowsCustomKafkaOutboxPublisherToTakePrecedence() {
        KafkaOutboxPublisher custom = mock(KafkaOutboxPublisher.class);
        contextRunner
                .withBean("outboxKafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean(KafkaOutboxPublisher.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(KafkaOutboxPublisher.class);
                    assertThat(context.getBean(KafkaOutboxPublisher.class)).isSameAs(custom);
                });
    }

}
