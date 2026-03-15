package com.jawad.pulselink.messaging.routing;

import com.jawad.pulselink.domain.event.ClinicalEvent;

/**
 * Strategy interface for Kafka topic routing decisions.
 *
 * Implementations select the optimal topic/partition strategy
 * based on event urgency, resource type, and system load.
 */
public interface EventRouter {
    /**
     * Resolves the Kafka topic for the given clinical event.
     * @param event the incoming clinical event
     * @return Kafka topic name
     */
    String resolveDestinationTopic(ClinicalEvent event);

    /**
     * Resolves the partition key (for consistent hashing).
     * Default: patientId for per-patient ordering.
     */
    default String resolvePartitionKey(ClinicalEvent event) {
        return event.getPatientId();
    }
}
