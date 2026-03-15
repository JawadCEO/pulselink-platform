package com.jawad.pulselink.messaging;

import com.jawad.pulselink.domain.event.ClinicalEvent;
import com.jawad.pulselink.domain.event.EventStatus;
import com.jawad.pulselink.domain.event.UrgencyLevel;
import com.jawad.pulselink.messaging.routing.UrgencyBasedEventRouter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UrgencyBasedEventRouter — Unit Tests")
class UrgencyBasedEventRouterTest {

    private UrgencyBasedEventRouter router;

    @BeforeEach
    void setUp() {
        router = new UrgencyBasedEventRouter();
        ReflectionTestUtils.setField(router, "alertsTopic",  "pulselink.alerts");
        ReflectionTestUtils.setField(router, "eventsTopic",  "pulselink.events");
        ReflectionTestUtils.setField(router, "recordsTopic", "pulselink.records");
    }

    @ParameterizedTest(name = "urgency [{0}] should route to [{1}]")
    @CsvSource({
        "CRITICAL,     pulselink.alerts",
        "URGENT,       pulselink.alerts",
        "ROUTINE,      pulselink.events",
        "INFORMATIONAL,pulselink.records"
    })
    @DisplayName("resolveDestinationTopic — urgency-to-topic mapping")
    void resolveDestinationTopic_correctMapping(UrgencyLevel urgency, String expectedTopic) {
        ClinicalEvent event = buildEvent(urgency, "physician-x");
        assertThat(router.resolveDestinationTopic(event)).isEqualTo(expectedTopic.trim());
    }

    @ParameterizedTest(name = "CRITICAL with physician [{1}] → partitionKey=[{1}]")
    @CsvSource({
        "physician-001,physician-001",
        "physician-002,physician-002"
    })
    @DisplayName("resolvePartitionKey — CRITICAL events use physicianId for partition key")
    void resolvePartitionKey_critical_usesPhysicianId(String physicianId, String expectedKey) {
        ClinicalEvent event = buildEvent(UrgencyLevel.CRITICAL, physicianId);
        assertThat(router.resolvePartitionKey(event)).isEqualTo(expectedKey);
    }

    @ParameterizedTest(name = "ROUTINE urgency → partitionKey = patientId")
    @CsvSource({"patient-aaa", "patient-bbb", "patient-ccc"})
    @DisplayName("resolvePartitionKey — non-CRITICAL events use patientId for per-patient ordering")
    void resolvePartitionKey_routine_usesPatientId(String patientId) {
        ClinicalEvent event = ClinicalEvent.builder()
                .id(UUID.randomUUID()).patientId(patientId)
                .urgencyLevel(UrgencyLevel.ROUTINE)
                .fhirResourceType("Observation").fhirPayload("{}")
                .eventStatus(EventStatus.RECEIVED).ingestedAt(Instant.now()).retryCount(0)
                .build();
        assertThat(router.resolvePartitionKey(event)).isEqualTo(patientId);
    }

    private ClinicalEvent buildEvent(UrgencyLevel urgency, String physicianId) {
        return ClinicalEvent.builder()
                .id(UUID.randomUUID()).patientId("patient-test")
                .urgencyLevel(urgency).targetPhysicianId(physicianId)
                .fhirResourceType("Observation").fhirPayload("{}")
                .eventStatus(EventStatus.RECEIVED).ingestedAt(Instant.now()).retryCount(0)
                .build();
    }
}
