package com.jawad.pulselink.messaging.routing;

import com.jawad.pulselink.domain.event.ClinicalEvent;
import com.jawad.pulselink.domain.event.UrgencyLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class UrgencyBasedEventRouter implements EventRouter {

    private static final Logger log = LoggerFactory.getLogger(UrgencyBasedEventRouter.class);

    @Value("${pulselink.kafka.topics.alerts:pulselink.alerts}")
    private String alertsTopic;

    @Value("${pulselink.kafka.topics.events:pulselink.events}")
    private String eventsTopic;

    @Value("${pulselink.kafka.topics.records:pulselink.records}")
    private String recordsTopic;

    @Override
    public String resolveDestinationTopic(ClinicalEvent event) {
        String topic = switch (event.getUrgencyLevel()) {
            case CRITICAL, URGENT -> alertsTopic;
            case ROUTINE          -> eventsTopic;
            case INFORMATIONAL    -> recordsTopic;
        };
        log.debug("EventRouter: {} [urgency={}] → topic={}",
                event.getFhirResourceType(), event.getUrgencyLevel(), topic);
        return topic;
    }

    @Override
    public String resolvePartitionKey(ClinicalEvent event) {
        if (event.getUrgencyLevel() == UrgencyLevel.CRITICAL
                && event.getTargetPhysicianId() != null) {
            return event.getTargetPhysicianId();
        }
        return event.getPatientId();
    }
}
