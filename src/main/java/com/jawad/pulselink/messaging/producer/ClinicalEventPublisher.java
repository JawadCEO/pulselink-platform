package com.jawad.pulselink.messaging.producer;

import com.jawad.pulselink.domain.event.ClinicalEvent;
import com.jawad.pulselink.domain.event.EventStatus;
import com.jawad.pulselink.messaging.routing.EventRouter;
import com.jawad.pulselink.repository.ClinicalEventRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

@Component
public class ClinicalEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ClinicalEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final EventRouter eventRouter;
    private final ClinicalEventRepository eventRepository;

    public ClinicalEventPublisher(KafkaTemplate<String, Object> kafkaTemplate,
                                   EventRouter eventRouter,
                                   ClinicalEventRepository eventRepository) {
        this.kafkaTemplate = kafkaTemplate;
        this.eventRouter = eventRouter;
        this.eventRepository = eventRepository;
    }

    @CircuitBreaker(name = "kafka-publish", fallbackMethod = "publishToDlq")
    public CompletableFuture<SendResult<String, Object>> publish(ClinicalEvent event) {
        String topic   = eventRouter.resolveDestinationTopic(event);
        String key     = eventRouter.resolvePartitionKey(event);
        long   startNs = System.nanoTime();

        event.setEventStatus(EventStatus.ROUTING);
        event.setKafkaTopic(topic);

        CompletableFuture<SendResult<String, Object>> future =
                kafkaTemplate.send(topic, key, event);

        future.whenComplete((result, ex) -> {
            long latencyNs = System.nanoTime() - startNs;
            if (ex != null) {
                log.error("[PulseLink] Publish failed event={} topic={}: {}",
                        event.getId(), topic, ex.getMessage());
                event.setEventStatus(EventStatus.FAILED);
            } else {
                int  partition = result.getRecordMetadata().partition();
                long offset    = result.getRecordMetadata().offset();
                event.setKafkaPartition(partition);
                event.setRoutingLatencyNanos(latencyNs);
                event.setEventStatus(EventStatus.DELIVERED);
                event.setRoutedAt(Instant.now());
                log.info("[PulseLink] Published event={} topic={} partition={} offset={} latency={}µs",
                        event.getId(), topic, partition, offset, latencyNs / 1000);
            }
            eventRepository.save(event);
        });
        return future;
    }

    public CompletableFuture<SendResult<String, Object>> publishToDlq(ClinicalEvent event, Throwable t) {
        log.error("[PulseLink] Circuit OPEN — DLQ fallback for event {}: {}", event.getId(), t.getMessage());
        event.setEventStatus(EventStatus.FAILED);
        eventRepository.save(event);
        return kafkaTemplate.send("pulselink.dlq", event.getPatientId(), event);
    }
}
