package com.jawad.pulselink.domain.audit;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_trail", indexes = {
    @Index(name = "idx_audit_event_id",  columnList = "clinicalEventId"),
    @Index(name = "idx_audit_actor",     columnList = "actorUsername"),
    @Index(name = "idx_audit_timestamp", columnList = "occurredAt DESC")
})
public class AuditTrail {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID clinicalEventId;

    @Column(nullable = false, length = 50)
    private String actorUsername;

    @Column(nullable = false, length = 30)
    private String action;

    @Column(length = 30)
    private String previousStatus;

    @Column(length = 30)
    private String newStatus;

    @Column(length = 45)
    private String actorIpAddress;

    @Column
    private Instant occurredAt;

    @PrePersist
    void stamp() { if (occurredAt == null) occurredAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getClinicalEventId() { return clinicalEventId; }
    public void setClinicalEventId(UUID v) { this.clinicalEventId = v; }
    public String getActorUsername() { return actorUsername; }
    public void setActorUsername(String v) { this.actorUsername = v; }
    public String getAction() { return action; }
    public void setAction(String v) { this.action = v; }
    public Instant getOccurredAt() { return occurredAt; }
}
