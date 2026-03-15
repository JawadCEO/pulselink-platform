package com.jawad.pulselink.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * PulseLink Kafka topic topology.
 *
 * <p>Three-tier topic design aligned with {@link com.jawad.pulselink.messaging.routing.UrgencyBasedEventRouter}:
 * <pre>
 *   pulselink.alerts  — 6 partitions  (CRITICAL/URGENT, flush.messages=1 for latency)
 *   pulselink.events  — 12 partitions (ROUTINE,  lz4 batch, 35K+ events/hour)
 *   pulselink.records — 3 partitions  (INFORMATIONAL, archival)
 *   pulselink.dlq     — 3 partitions  (dead-letter queue, 30-day retention)
 * </pre>
 *
 * <p>All topics: replication factor 3, min.insync.replicas=2 for durability.
 */
@Configuration
public class KafkaTopicConfig {

    @Value("${pulselink.kafka.topics.alerts:pulselink.alerts}")
    private String alertsTopic;

    @Value("${pulselink.kafka.topics.events:pulselink.events}")
    private String eventsTopic;

    @Value("${pulselink.kafka.topics.records:pulselink.records}")
    private String recordsTopic;

    @Value("${pulselink.kafka.topics.dlq:pulselink.dlq}")
    private String dlqTopic;

    /** Low-latency alert topic — physician notification SLO target: <1.1s */
    @Bean
    public NewTopic alertsTopic() {
        return TopicBuilder.name(alertsTopic)
                .partitions(6).replicas(3)
                .config("compression.type",    "snappy")
                .config("flush.messages",       "1")      // immediate flush for latency
                .config("segment.ms",           "60000")
                .config("retention.ms",         "86400000")
                .config("min.insync.replicas",  "2")
                .build();
    }

    /** High-throughput event topic — 35K+/hour batch optimized */
    @Bean
    public NewTopic eventsTopic() {
        return TopicBuilder.name(eventsTopic)
                .partitions(12).replicas(3)
                .config("compression.type",    "lz4")
                .config("batch.size",          "32768")
                .config("linger.ms",           "5")
                .config("retention.ms",         "604800000")  // 7 days
                .config("min.insync.replicas",  "2")
                .build();
    }

    @Bean
    public NewTopic recordsTopic() {
        return TopicBuilder.name(recordsTopic)
                .partitions(3).replicas(3)
                .config("compression.type",    "gzip")
                .config("retention.ms",         "2592000000")  // 30 days
                .build();
    }

    @Bean
    public NewTopic dlqTopic() {
        return TopicBuilder.name(dlqTopic)
                .partitions(3).replicas(2)
                .config("retention.ms", "2592000000")
                .build();
    }
}
