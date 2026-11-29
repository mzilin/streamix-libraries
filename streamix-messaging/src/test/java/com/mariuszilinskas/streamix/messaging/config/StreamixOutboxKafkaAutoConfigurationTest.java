package com.mariuszilinskas.streamix.messaging.config;

import com.mariuszilinskas.streamix.messaging.kafka.KafkaOutboxPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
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

    @Test
    void registersOutboxKafkaTemplate_whenKafkaPropertiesPresent() {
        contextRunner
                .withBean(KafkaProperties.class, KafkaProperties::new)
                .run(context -> assertThat(context).hasBean("outboxKafkaTemplate"));
    }

    @Test
    void doesNotRegisterOutboxKafkaTemplate_whenKafkaPropertiesAbsent() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean("outboxKafkaTemplate"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void allowsCustomOutboxKafkaTemplateToTakePrecedence() {
        KafkaTemplate<String, byte[]> custom = mock(KafkaTemplate.class);
        contextRunner
                .withBean(KafkaProperties.class, KafkaProperties::new)
                .withBean("outboxKafkaTemplate", KafkaTemplate.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasBean("outboxKafkaTemplate");
                    assertThat(context.getBean("outboxKafkaTemplate", KafkaTemplate.class)).isSameAs(custom);
                });
    }

    @Test
    void usesConfiguredPublishTimeout() {
        contextRunner
                .withBean("outboxKafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withPropertyValues("streamix.outbox.relay.kafka.publish-timeout-ms=3000")
                .run(context -> assertThat(context).hasSingleBean(KafkaOutboxPublisher.class));
    }

}
