package com.jawad.pulselink.dto.response;

import com.jawad.pulselink.domain.event.EventStatus;
import com.jawad.pulselink.domain.event.UrgencyLevel;
import java.time.Instant;
import java.util.UUID;

public class ClinicalEventResponse {
    private UUID id;
    private String patientId;
    private String fhirResourceType;
    private EventStatus eventStatus;
    private UrgencyLevel urgencyLevel;
    private String targetPhysicianId;
    private String kafkaTopic;
    private Integer kafkaPartition;
    private double routingLatencyMs;
    private Instant ingestedAt;
    private Instant routedAt;
    private Instant physicianAlertedAt;
    private int retryCount;

    // Builder
    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final ClinicalEventResponse r = new ClinicalEventResponse();
        public Builder id(UUID v)                    { r.id = v; return this; }
        public Builder patientId(String v)           { r.patientId = v; return this; }
        public Builder fhirResourceType(String v)    { r.fhirResourceType = v; return this; }
        public Builder eventStatus(EventStatus v)    { r.eventStatus = v; return this; }
        public Builder urgencyLevel(UrgencyLevel v)  { r.urgencyLevel = v; return this; }
        public Builder targetPhysicianId(String v)   { r.targetPhysicianId = v; return this; }
        public Builder kafkaTopic(String v)          { r.kafkaTopic = v; return this; }
        public Builder kafkaPartition(Integer v)     { r.kafkaPartition = v; return this; }
        public Builder routingLatencyMs(double v)    { r.routingLatencyMs = v; return this; }
        public Builder ingestedAt(Instant v)         { r.ingestedAt = v; return this; }
        public Builder routedAt(Instant v)           { r.routedAt = v; return this; }
        public Builder physicianAlertedAt(Instant v) { r.physicianAlertedAt = v; return this; }
        public Builder retryCount(int v)             { r.retryCount = v; return this; }
        public ClinicalEventResponse build()         { return r; }
    }

    public UUID getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getFhirResourceType() { return fhirResourceType; }
    public EventStatus getEventStatus() { return eventStatus; }
    public UrgencyLevel getUrgencyLevel() { return urgencyLevel; }
    public String getTargetPhysicianId() { return targetPhysicianId; }
    public String getKafkaTopic() { return kafkaTopic; }
    public Integer getKafkaPartition() { return kafkaPartition; }
    public double getRoutingLatencyMs() { return routingLatencyMs; }
    public Instant getIngestedAt() { return ingestedAt; }
    public Instant getRoutedAt() { return routedAt; }
    public Instant getPhysicianAlertedAt() { return physicianAlertedAt; }
    public int getRetryCount() { return retryCount; }
}
