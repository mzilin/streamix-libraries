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
import org.springframework.boot.kafka.autoconfigure.KafkaListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.RecordInterceptor;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.kafka.support.serializer.DeserializationException;

import java.util.Map;

@AutoConfiguration
@ConditionalOnClass({KafkaTemplate.class, ConcurrentKafkaListenerContainerFactory.class})
@ConditionalOnProperty(prefix = "streamix.messaging.kafka.listener", name = "enabled", havingValue = "true", matchIfMissing = false)
public class StreamixKafkaListenerAutoConfiguration {

    /**
     * Creates a dedicated KafkaTemplate with ByteArraySerializer for DLT publishing.
     * DLT messages must carry raw bytes — when a DeserializationException occurs the value
     * in the ConsumerRecord is already byte[], which KafkaAvroSerializer cannot handle.
     */
    @Bean("dltKafkaTemplate")
    @ConditionalOnBean(ProducerFactory.class)
    @ConditionalOnMissingBean(name = "dltKafkaTemplate")
    @SuppressWarnings({"unchecked", "rawtypes"})
    public KafkaTemplate<?, byte[]> dltKafkaTemplate(ProducerFactory<?, ?> producerFactory) {
        ProducerFactory<Object, byte[]> dltFactory = (ProducerFactory<Object, byte[]>)
                ((ProducerFactory) producerFactory).copyWithConfigurationOverride(Map.of(
                        ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class
                ));
        return new KafkaTemplate<>(dltFactory);
    }

    @Bean
    @ConditionalOnBean(name = "dltKafkaTemplate")
    @ConditionalOnMissingBean(DefaultErrorHandler.class)
    @SuppressWarnings("unchecked")
    public DefaultErrorHandler kafkaErrorHandler(
            @Qualifier("dltKafkaTemplate") KafkaTemplate<?, byte[]> dltKafkaTemplate
    ) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                (KafkaTemplate<Object, byte[]>) dltKafkaTemplate,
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
    @ConditionalOnBean({ConsumerFactory.class, DefaultErrorHandler.class})
    @ConditionalOnMissingBean(ConcurrentKafkaListenerContainerFactory.class)
    public ConcurrentKafkaListenerContainerFactory<Object, Object> kafkaListenerContainerFactory(
            ConsumerFactory<Object, Object> consumerFactory,
            ObjectProvider<KafkaListenerContainerFactoryConfigurer> configurerProvider,
            DefaultErrorHandler kafkaErrorHandler,
            ObjectProvider<RecordInterceptor<Object, Object>> recordInterceptor
    ) {
        ConcurrentKafkaListenerContainerFactory<Object, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        KafkaListenerContainerFactoryConfigurer configurer = configurerProvider.getIfAvailable();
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
