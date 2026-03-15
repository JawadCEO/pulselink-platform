package com.jawad.pulselink.domain.event;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "clinical_events", indexes = {
    @Index(name = "idx_ce_patient",   columnList = "patientId"),
    @Index(name = "idx_ce_status",    columnList = "eventStatus"),
    @Index(name = "idx_ce_physician", columnList = "targetPhysicianId"),
    @Index(name = "idx_ce_ingested",  columnList = "ingestedAt DESC"),
    @Index(name = "idx_ce_urgency",   columnList = "urgencyLevel, eventStatus")
})
public class ClinicalEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String patientId;

    @Column(nullable = false, length = 50)
    private String fhirResourceType;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String fhirPayload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EventStatus eventStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UrgencyLevel urgencyLevel;

    @Column(length = 100)
    private String targetPhysicianId;

    @Column
    private Integer kafkaPartition;

    @Column(length = 100)
    private String kafkaTopic;

    @Column
    private Long routingLatencyNanos;

    @Column(nullable = false)
    private int retryCount = 0;

    @Column(nullable = false, updatable = false)
    private Instant ingestedAt;

    @Column private Instant routedAt;
    @Column private Instant physicianAlertedAt;

    @PrePersist
    void onIngest() {
        if (ingestedAt == null)  ingestedAt  = Instant.now();
        if (eventStatus == null) eventStatus = EventStatus.RECEIVED;
        if (urgencyLevel == null) urgencyLevel = UrgencyLevel.ROUTINE;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }
    public String getFhirResourceType() { return fhirResourceType; }
    public void setFhirResourceType(String v) { this.fhirResourceType = v; }
    public String getFhirPayload() { return fhirPayload; }
    public void setFhirPayload(String fhirPayload) { this.fhirPayload = fhirPayload; }
    public EventStatus getEventStatus() { return eventStatus; }
    public void setEventStatus(EventStatus eventStatus) { this.eventStatus = eventStatus; }
    public UrgencyLevel getUrgencyLevel() { return urgencyLevel; }
    public void setUrgencyLevel(UrgencyLevel urgencyLevel) { this.urgencyLevel = urgencyLevel; }
    public String getTargetPhysicianId() { return targetPhysicianId; }
    public void setTargetPhysicianId(String v) { this.targetPhysicianId = v; }
    public Integer getKafkaPartition() { return kafkaPartition; }
    public void setKafkaPartition(Integer kafkaPartition) { this.kafkaPartition = kafkaPartition; }
    public String getKafkaTopic() { return kafkaTopic; }
    public void setKafkaTopic(String kafkaTopic) { this.kafkaTopic = kafkaTopic; }
    public Long getRoutingLatencyNanos() { return routingLatencyNanos; }
    public void setRoutingLatencyNanos(Long v) { this.routingLatencyNanos = v; }
    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }
    public Instant getIngestedAt() { return ingestedAt; }
    public void setIngestedAt(Instant ingestedAt) { this.ingestedAt = ingestedAt; }
    public Instant getRoutedAt() { return routedAt; }
    public void setRoutedAt(Instant routedAt) { this.routedAt = routedAt; }
    public Instant getPhysicianAlertedAt() { return physicianAlertedAt; }
    public void setPhysicianAlertedAt(Instant v) { this.physicianAlertedAt = v; }
}
