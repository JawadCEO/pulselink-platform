package com.jawad.pulselink.websocket;

import com.jawad.pulselink.domain.event.ClinicalEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class PhysicianAlertBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(PhysicianAlertBroadcaster.class);

    private final SimpMessagingTemplate messagingTemplate;

    public PhysicianAlertBroadcaster(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void broadcastToPhysician(ClinicalEvent event) {
        String physicianId = event.getTargetPhysicianId();
        if (physicianId == null || physicianId.isBlank()) {
            messagingTemplate.convertAndSend("/topic/alerts/general", toAlertPayload(event));
            log.info("[WS] Broadcast general alert event={}", event.getId());
            return;
        }
        String destination = "/topic/physician/" + physicianId + "/alerts";
        messagingTemplate.convertAndSend(destination, toAlertPayload(event));
        log.info("[WS] Alert pushed to physician={} event={}", physicianId, event.getId());
    }

    private AlertPayload toAlertPayload(ClinicalEvent event) {
        return new AlertPayload(
            event.getId().toString(),
            event.getPatientId(),
            event.getFhirResourceType(),
            event.getUrgencyLevel().name(),
            event.getIngestedAt() != null ? event.getIngestedAt().toEpochMilli() : 0L
        );
    }

    record AlertPayload(String eventId, String patientId, String resourceType,
                        String urgency, long ingestedAtEpochMs) {}
}
