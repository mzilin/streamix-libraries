package com.mariuszilinskas.streamix.messaging.config;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.kafka.autoconfigure.ConcurrentKafkaListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.RecordInterceptor;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.kafka.support.serializer.DeserializationException;

import java.util.LinkedHashMap;
import java.util.Map;

@AutoConfiguration(
        afterName = "org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
)
@ConditionalOnClass({
        KafkaTemplate.class,
        ConcurrentKafkaListenerContainerFactory.class,
        ConcurrentKafkaListenerContainerFactoryConfigurer.class
})
@ConditionalOnProperty(
        prefix = "streamix.messaging.kafka.listener",
        name = "enabled",
        havingValue = "true"
)
public class StreamixKafkaListenerAutoConfiguration {

    @Bean("dltKafkaTemplate")
    @ConditionalOnBean(name = "kafkaTemplate")
    @ConditionalOnMissingBean(name = "dltKafkaTemplate")
    @SuppressWarnings({"unchecked", "rawtypes"})
    public KafkaTemplate<Object, byte[]> dltKafkaTemplate(
            @Qualifier("kafkaTemplate") KafkaTemplate<Object, Object> kafkaTemplate
    ) {
        ProducerFactory<Object, byte[]> dltProducerFactory =
                (ProducerFactory<Object, byte[]>)
                        ((ProducerFactory) kafkaTemplate.getProducerFactory())
                                .copyWithConfigurationOverride(Map.of(
                                        ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                                        ByteArraySerializer.class
                                ));
        return new KafkaTemplate<>(dltProducerFactory);
    }

    @Bean
    @ConditionalOnBean(name = {"kafkaTemplate", "dltKafkaTemplate"})
    @ConditionalOnMissingBean(DefaultErrorHandler.class)
    public DefaultErrorHandler kafkaErrorHandler(
            @Qualifier("kafkaTemplate") KafkaTemplate<Object, Object> kafkaTemplate,
            @Qualifier("dltKafkaTemplate") KafkaTemplate<Object, byte[]> dltKafkaTemplate
    ) {
        Map<Class<?>, KafkaOperations<?, ?>> templates = new LinkedHashMap<>();
        templates.put(byte[].class, dltKafkaTemplate);
        templates.put(Object.class, kafkaTemplate);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                templates,
                (record, exception) -> new TopicPartition(record.topic() + ".dlt", record.partition())
        );
        recoverer.setFailIfSendResultIsError(true);

        ExponentialBackOffWithMaxRetries backoff = new ExponentialBackOffWithMaxRetries(3);
        backoff.setInitialInterval(1_000L);
        backoff.setMultiplier(2.0);
        backoff.setMaxInterval(10_000L);

        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backoff);
        handler.addNotRetryableExceptions(DeserializationException.class);
        return handler;
    }

    @Bean
    @ConditionalOnBean({DefaultErrorHandler.class, ConsumerFactory.class})
    @ConditionalOnMissingBean(ConcurrentKafkaListenerContainerFactory.class)
    public ConcurrentKafkaListenerContainerFactory<Object, Object> kafkaListenerContainerFactory(
            ConsumerFactory<Object, Object> consumerFactory,
            ObjectProvider<ConcurrentKafkaListenerContainerFactoryConfigurer> configurerProvider,
            DefaultErrorHandler kafkaErrorHandler,
            ObjectProvider<RecordInterceptor<Object, Object>> recordInterceptor
    ) {
        ConcurrentKafkaListenerContainerFactory<Object, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        ConcurrentKafkaListenerContainerFactoryConfigurer configurer = configurerProvider.getIfAvailable();
        if (configurer != null) {
            configurer.configure(factory, consumerFactory);
        } else {
            factory.setConsumerFactory(consumerFactory);
        }
        factory.setCommonErrorHandler(kafkaErrorHandler);
        recordInterceptor.ifAvailable(factory::setRecordInterceptor);
        return factory;
    }

}
