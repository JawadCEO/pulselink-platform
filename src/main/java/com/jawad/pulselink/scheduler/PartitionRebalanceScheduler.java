package com.jawad.pulselink.scheduler;

import com.jawad.pulselink.domain.event.ClinicalEvent;
import com.jawad.pulselink.domain.event.EventStatus;
import com.jawad.pulselink.messaging.producer.ClinicalEventPublisher;
import com.jawad.pulselink.repository.ClinicalEventRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class PartitionRebalanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(PartitionRebalanceScheduler.class);

    private final ClinicalEventRepository eventRepository;
    private final ClinicalEventPublisher publisher;
    private final MeterRegistry meterRegistry;

    @Value("${pulselink.scheduler.stall-threshold-minutes:5}")
    private int stallThresholdMinutes;

    @Value("${pulselink.scheduler.p99-slo-ms:800}")
    private long p99SloMs;

    public PartitionRebalanceScheduler(ClinicalEventRepository eventRepository,
                                        ClinicalEventPublisher publisher,
                                        MeterRegistry meterRegistry) {
        this.eventRepository = eventRepository;
        this.publisher = publisher;
        this.meterRegistry = meterRegistry;
    }

    @Scheduled(fixedDelayString = "${pulselink.scheduler.requeue-interval-ms:300000}")
    @Transactional
    public void requeueStalledEvents() {
        Timer.Sample sample = Timer.start(meterRegistry);
        Instant threshold = Instant.now().minus(stallThresholdMinutes, ChronoUnit.MINUTES);
        List<ClinicalEvent> stalledEvents = eventRepository
                .findStalledEvents(EventStatus.FAILED, threshold, 500);
        if (!stalledEvents.isEmpty()) {
            log.info("[Scheduler] Requeueing {} stalled events", stalledEvents.size());
            stalledEvents.forEach(event -> {
                event.setEventStatus(EventStatus.QUEUED);
                event.setRetryCount(event.getRetryCount() + 1);
                eventRepository.save(event);
                publisher.publish(event);
            });
            meterRegistry.counter("pulselink.scheduler.requeued").increment(stalledEvents.size());
        }
        long elapsed = sample.stop(meterRegistry.timer("pulselink.scheduler.duration", "task", "requeue")) / 1_000_000L;
        if (elapsed > p99SloMs) {
            log.warn("[Scheduler] requeueStalledEvents took {}ms (SLO: {}ms)", elapsed, p99SloMs);
        }
    }

    @Scheduled(fixedDelay = 60000)
    public void reportThroughputMetrics() {
        Instant oneHourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
        long eventsPerHour = eventRepository.countIngestedSince(oneHourAgo);
        Double avgLatencyNs = eventRepository.avgRoutingLatencyNanosFor(
                EventStatus.PHYSICIAN_ALERTED, oneHourAgo);
        meterRegistry.gauge("pulselink.throughput.events_per_hour", eventsPerHour);
        if (avgLatencyNs != null) {
            double avgMs = avgLatencyNs / 1_000_000.0;
            meterRegistry.gauge("pulselink.latency.avg_ms", avgMs);
            log.info("[Scheduler] Throughput={}/hr AvgLatency={}ms", eventsPerHour, String.format("%.1f", avgMs));
        }
    }

    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void purgeDeadLetterQueue() {
        Instant cutoff = Instant.now().minus(30, ChronoUnit.DAYS);
        int purged = eventRepository.purgeDeadLetterBefore(EventStatus.DEAD_LETTER, cutoff);
        log.info("[Scheduler] DLQ purge: removed {} entries", purged);
        meterRegistry.counter("pulselink.scheduler.dlq.purged").increment(purged);
    }
}
