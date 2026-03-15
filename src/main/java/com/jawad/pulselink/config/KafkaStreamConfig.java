package com.jawad.pulselink.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import java.util.HashMap;
import java.util.Map;

/**
 * Kafka producer/consumer stream configuration.
 *
 * Producer tuning for 35K events/hour:
 *   batch.size=32KB + linger.ms=5 → amortizes serialization overhead
 *   enable.idempotence=true       → exactly-once without 2PC cost
 *   compression=lz4               → ~60% size reduction on FHIR JSON
 *
 * Consumer tuning:
 *   concurrency=4                 → 4 threads per listener group
 *   max.poll.records=500          → reduce round-trip overhead
 *   fetch.min.bytes=16384         → batch fetch, not per-message
 */
@Configuration
public class KafkaStreamConfig {

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,          bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,        StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,      JsonSerializer.class);
        props.put(ProducerConfig.BATCH_SIZE_CONFIG,                  32768);
        props.put(ProducerConfig.LINGER_MS_CONFIG,                   5);
        props.put(ProducerConfig.COMPRESSION_TYPE_CONFIG,            "lz4");
        props.put(ProducerConfig.ACKS_CONFIG,                        "all");
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,          true);
        props.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props));
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, Object> batchKafkaListenerContainerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,      bootstrapServers);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,  StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        props.put(JsonDeserializer.TRUSTED_PACKAGES,             "com.jawad.pulselink.*");
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG,        500);
        props.put(ConsumerConfig.FETCH_MIN_BYTES_CONFIG,         16384);
        props.put(ConsumerConfig.FETCH_MAX_WAIT_MS_CONFIG,       500);
        props.put(ConsumerConfig.SESSION_TIMEOUT_MS_CONFIG,      30000);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,       "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,      false);

        var factory = new ConcurrentKafkaListenerContainerFactory<String, Object>();
        factory.setConsumerFactory(new DefaultKafkaConsumerFactory<>(props));
        factory.setConcurrency(4);
        factory.setBatchListener(true);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.BATCH);
        return factory;
    }
}
