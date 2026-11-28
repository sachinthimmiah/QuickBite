
package com.quickbite.order.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import com.quickbite.order.dto.OrderEvent;

@Configuration
public class KafkaConsumerConfig {

    // Handles failed Kafka messages and sends them to DLT
    @Bean
    public DefaultErrorHandler errorHandler(
            @Qualifier("dltKafkaTemplate")
            KafkaTemplate<String, Object> kafkaTemplate) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) ->
                                new TopicPartition(
                                        record.topic() + ".DLT",
                                        record.partition()
                                )
                );

        FixedBackOff backOff = new FixedBackOff(1000L, 2L);

        return new DefaultErrorHandler(recoverer, backOff);
    }

    // Dead Letter Topic for failed payment events
    @Bean
    public NewTopic paymentDeadLetterTopic() {

        return TopicBuilder.name("quickbite-payments.DLT")
                .partitions(1)
                .replicas(1)
                .build();
    }

    // Supports JSON events and raw byte[] messages
    @Bean
    public DelegatingByTypeSerializer valueSerializer() {

        Map<Class<?>, Serializer<?>> serializers =
                new LinkedHashMap<>();

        serializers.put(byte[].class, new ByteArraySerializer());
        serializers.put(Object.class, new JacksonJsonSerializer<>());

        return new DelegatingByTypeSerializer(serializers, true);
    }

    // Shared Kafka producer factory
    @Bean
    public ProducerFactory<String, Object> producerFactory(
            KafkaProperties kafkaProperties) {

        return new DefaultKafkaProducerFactory<>(
                kafkaProperties.buildProducerProperties(),
                new StringSerializer(),
                valueSerializer()
        );
    }

    // Existing OrderEventProducer uses this template
    @Bean
    public KafkaTemplate<String, OrderEvent> kafkaTemplate(
            ProducerFactory<String, Object> producerFactory) {

        @SuppressWarnings("unchecked")
        ProducerFactory<String, OrderEvent> typedFactory =
                (ProducerFactory<String, OrderEvent>)
                (ProducerFactory<?, ?>) producerFactory;

        return new KafkaTemplate<>(typedFactory);
    }

    // Used by DeadLetterPublishingRecoverer
    @Bean
    public KafkaTemplate<String, Object> dltKafkaTemplate(
            ProducerFactory<String, Object> producerFactory) {

        return new KafkaTemplate<>(producerFactory);
    }
}
