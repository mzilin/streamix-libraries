package com.mariuszilinskas.streamix.messaging.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.amqp.autoconfigure.RabbitTemplateCustomizer;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class StreamixRabbitMqListenerAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(StreamixRabbitMqListenerAutoConfiguration.class))
            .withPropertyValues("streamix.messaging.rabbitmq.listener.enabled=true");

    @Test
    void registersJacksonMessageConverter() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(MessageConverter.class);
            assertThat(context.getBean(MessageConverter.class))
                    .isInstanceOf(JacksonJsonMessageConverter.class);
        });
    }

    @Test
    void allowsCustomMessageConverterToTakePrecedence() {
        MessageConverter custom = mock(MessageConverter.class);
        contextRunner
                .withBean(MessageConverter.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(MessageConverter.class);
                    assertThat(context.getBean(MessageConverter.class)).isSameAs(custom);
                });
    }

    @Test
    void doesNotRegisterRabbitTemplateCustomizer() {
        contextRunner
                .withBean(RabbitTemplate.class, () -> mock(RabbitTemplate.class))
                .run(context -> assertThat(context).doesNotHaveBean(RabbitTemplateCustomizer.class));
    }

    @Test
    void skipsAllBeans_whenListenerDisabledViaProperty() {
        contextRunner
                .withPropertyValues("streamix.messaging.rabbitmq.listener.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(MessageConverter.class));
    }

}
