package com.jawad.pulselink.domain.event;

/**
 * Urgency tiers drive EventRouter topic selection:
 *   CRITICAL/URGENT  → pulselink.alerts  (6 partitions, flush.messages=1)
 *   ROUTINE          → pulselink.events  (12 partitions, batch optimized)
 *   INFORMATIONAL    → pulselink.records (3 partitions, archival)
 */
public enum UrgencyLevel {
    CRITICAL, URGENT, ROUTINE, INFORMATIONAL
}
