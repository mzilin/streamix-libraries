package com.mariuszilinskas.streamix.messaging.config;

import com.mariuszilinskas.streamix.messaging.kafka.KafkaOutboxPublisher;
import com.mariuszilinskas.streamix.messaging.properties.OutboxRelayKafkaProperties;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

import java.util.HashMap;
import java.util.Map;

@AutoConfiguration(after = StreamixOutboxAutoConfiguration.class)
@ConditionalOnClass({
        KafkaTemplate.class,
        KafkaProperties.class
})
@EnableConfigurationProperties(OutboxRelayKafkaProperties.class)
public class StreamixOutboxKafkaAutoConfiguration {

    @Bean
    @ConditionalOnBean(KafkaProperties.class)
    @ConditionalOnMissingBean(name = "outboxKafkaTemplate")
    public KafkaTemplate<String, byte[]> outboxKafkaTemplate(KafkaProperties kafkaProperties) {
        Map<String, Object> producerProps = new HashMap<>(kafkaProperties.buildProducerProperties());
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        ProducerFactory<String, byte[]> factory = new DefaultKafkaProducerFactory<>(producerProps);
        return new KafkaTemplate<>(factory);
    }

    @Bean
    @ConditionalOnBean(name = "outboxKafkaTemplate")
    @ConditionalOnMissingBean(KafkaOutboxPublisher.class)
    public KafkaOutboxPublisher kafkaOutboxPublisher(
            @Qualifier("outboxKafkaTemplate") KafkaTemplate<String, byte[]> kafkaTemplate,
            OutboxRelayKafkaProperties properties
    ) {
        return new KafkaOutboxPublisher(kafkaTemplate, properties.publishTimeoutMs());
    }

}
