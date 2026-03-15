package com.jawad.pulselink.messaging.consumer;

import com.jawad.pulselink.domain.event.ClinicalEvent;
import com.jawad.pulselink.domain.event.EventStatus;
import com.jawad.pulselink.repository.ClinicalEventRepository;
import com.jawad.pulselink.websocket.PhysicianAlertBroadcaster;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.List;

@Component
public class ClinicalEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ClinicalEventConsumer.class);

    private final ClinicalEventRepository eventRepository;
    private final PhysicianAlertBroadcaster alertBroadcaster;

    public ClinicalEventConsumer(ClinicalEventRepository eventRepository,
                                  PhysicianAlertBroadcaster alertBroadcaster) {
        this.eventRepository = eventRepository;
        this.alertBroadcaster = alertBroadcaster;
    }

    @KafkaListener(
        topics = "${pulselink.kafka.topics.events:pulselink.events}",
        groupId = "${pulselink.kafka.consumer.group-id:pulselink-event-consumers}",
        containerFactory = "batchKafkaListenerContainerFactory"
    )
    public void consumeEvents(@Payload List<ClinicalEvent> batch, Acknowledgment ack) {
        log.info("[PulseLink] Consuming event batch size={}", batch.size());
        try {
            Instant now = Instant.now();
            batch.forEach(e -> {
                e.setEventStatus(EventStatus.DELIVERED);
                e.setRoutedAt(now);
                if (e.getIngestedAt() != null) {
                    e.setRoutingLatencyNanos(
                        (now.toEpochMilli() - e.getIngestedAt().toEpochMilli()) * 1_000_000L);
                }
            });
            eventRepository.saveAll(batch);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("[PulseLink] Batch processing error: {}", e.getMessage());
        }
    }

    @KafkaListener(
        topics = "${pulselink.kafka.topics.alerts:pulselink.alerts}",
        groupId = "pulselink-alert-consumers",
        containerFactory = "batchKafkaListenerContainerFactory"
    )
    @CircuitBreaker(name = "alert-broadcaster", fallbackMethod = "alertFallback")
    public void consumeAlerts(@Payload List<ClinicalEvent> alerts, Acknowledgment ack) {
        for (ClinicalEvent alert : alerts) {
            try {
                dispatchPhysicianAlert(alert);
            } catch (Exception e) {
                log.error("[PulseLink] Alert dispatch failed event={}: {}", alert.getId(), e.getMessage());
            }
        }
        ack.acknowledge();
    }

    public void alertFallback(List<ClinicalEvent> alerts, Acknowledgment ack, Throwable t) {
        log.error("[PulseLink] Alert circuit OPEN. Marking {} events FAILED.", alerts.size());
        alerts.forEach(e -> {
            e.setEventStatus(EventStatus.FAILED);
            e.setRetryCount(e.getRetryCount() + 1);
        });
        eventRepository.saveAll(alerts);
        ack.acknowledge();
    }

    @KafkaListener(
        topics = "${pulselink.kafka.topics.dlq:pulselink.dlq}",
        groupId = "pulselink-dlq"
    )
    public void consumeDlq(@Payload ClinicalEvent event, Acknowledgment ack) {
        log.warn("[PulseLink] DLQ event={} retries={}", event.getId(), event.getRetryCount());
        event.setEventStatus(EventStatus.DEAD_LETTER);
        eventRepository.save(event);
        ack.acknowledge();
    }

    private void dispatchPhysicianAlert(ClinicalEvent event) {
        Instant now = Instant.now();
        alertBroadcaster.broadcastToPhysician(event);
        event.setEventStatus(EventStatus.PHYSICIAN_ALERTED);
        event.setPhysicianAlertedAt(now);
        if (event.getIngestedAt() != null) {
            event.setRoutingLatencyNanos(
                (now.toEpochMilli() - event.getIngestedAt().toEpochMilli()) * 1_000_000L);
        }
        eventRepository.save(event);
    }
}
