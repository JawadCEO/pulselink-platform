package com.jawad.pulselink.domain.event;

/**
 * ClinicalEvent lifecycle:
 * RECEIVED → QUEUED → ROUTING → DELIVERED → PHYSICIAN_ALERTED
 *                               ↓
 *                            FAILED → DEAD_LETTER
 */
public enum EventStatus {
    RECEIVED, QUEUED, ROUTING, DELIVERED, PHYSICIAN_ALERTED, FAILED, DEAD_LETTER
}
