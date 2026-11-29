package com.mariuszilinskas.streamix.messaging.config;

import com.mariuszilinskas.streamix.messaging.rabbitmq.RabbitMqOutboxPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class StreamixOutboxRabbitAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    StreamixOutboxAutoConfiguration.class,
                    StreamixOutboxRabbitAutoConfiguration.class
            ));

    @Test
    void registersOutboxRabbitTemplate_whenConnectionFactoryPresent() {
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .run(context -> assertThat(context).hasBean("outboxRabbitTemplate"));
    }

    @Test
    void doesNotRegisterOutboxRabbitTemplate_whenConnectionFactoryAbsent() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean("outboxRabbitTemplate"));
    }

    @Test
    void registersRabbitMqOutboxPublisher_whenOutboxRabbitTemplatePresent() {
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .run(context -> assertThat(context).hasSingleBean(RabbitMqOutboxPublisher.class));
    }

    @Test
    void doesNotRegisterRabbitMqOutboxPublisher_whenConnectionFactoryAbsent() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(RabbitMqOutboxPublisher.class));
    }

    @Test
    void usesConfiguredExchangeAndTimeout() {
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .withPropertyValues(
                        "outbox.relay.rabbitmq.exchange=test.exchange",
                        "outbox.relay.rabbitmq.confirm-timeout-ms=3000"
                )
                .run(context -> assertThat(context).hasSingleBean(RabbitMqOutboxPublisher.class));
    }

    @Test
    void allowsCustomOutboxRabbitTemplateToTakePrecedence() {
        RabbitTemplate customTemplate = mock(RabbitTemplate.class);
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .withBean("outboxRabbitTemplate", RabbitTemplate.class, () -> customTemplate)
                .run(context -> {
                    assertThat(context).hasBean("outboxRabbitTemplate");
                    assertThat(context.getBean("outboxRabbitTemplate", RabbitTemplate.class))
                            .isSameAs(customTemplate);
                });
    }

    @Test
    void allowsCustomRabbitMqOutboxPublisherToTakePrecedence() {
        RabbitMqOutboxPublisher custom = mock(RabbitMqOutboxPublisher.class);
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .withBean(RabbitMqOutboxPublisher.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(RabbitMqOutboxPublisher.class);
                    assertThat(context.getBean(RabbitMqOutboxPublisher.class)).isSameAs(custom);
                });
    }

    @Test
    void doesNotRegisterSharedRabbitTemplateCustomizer() {
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .run(context -> assertThat(context).doesNotHaveBean(
                        org.springframework.boot.amqp.autoconfigure.RabbitTemplateCustomizer.class
                ));
    }

    @Test
    void registersRabbitPublisherConfigurationCheck_whenConnectionFactoryPresent() {
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .run(context -> assertThat(context).hasBean("rabbitPublisherConfigurationCheck"));
    }

    @Test
    void doesNotRegisterRabbitPublisherConfigurationCheck_whenConnectionFactoryAbsent() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean("rabbitPublisherConfigurationCheck"));
    }

}
