package com.jawad.pulselink.service;

import com.jawad.pulselink.domain.event.ClinicalEvent;
import com.jawad.pulselink.domain.event.EventStatus;
import com.jawad.pulselink.domain.event.UrgencyLevel;
import com.jawad.pulselink.dto.request.IngestEventRequest;
import com.jawad.pulselink.dto.response.ClinicalEventResponse;
import com.jawad.pulselink.exception.EventNotFoundException;
import com.jawad.pulselink.messaging.producer.ClinicalEventPublisher;
import com.jawad.pulselink.repository.ClinicalEventRepository;
import com.jawad.pulselink.service.impl.ClinicalEventService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ClinicalEventService — Unit Tests")
class ClinicalEventServiceTest {

    @Mock private ClinicalEventRepository eventRepository;
    @Mock private ClinicalEventPublisher publisher;
    @InjectMocks private ClinicalEventService service;

    @ParameterizedTest(name = "ingest [{0}] urgency should persist and publish")
    @EnumSource(UrgencyLevel.class)
    @DisplayName("ingest — all urgency levels should persist and publish to Kafka")
    void ingest_allUrgencyLevels_persistAndPublish(UrgencyLevel urgency) {
        IngestEventRequest request = buildRequest("patient-001", "Observation", urgency);
        ClinicalEvent saved = buildEvent(request.getPatientId(), urgency);

        when(eventRepository.save(any())).thenReturn(saved);
        when(publisher.publish(any())).thenReturn(CompletableFuture.completedFuture(null));

        ClinicalEventResponse response = service.ingest(request);

        assertThat(response).isNotNull();
        assertThat(response.getUrgencyLevel()).isEqualTo(urgency);
        verify(eventRepository).save(any(ClinicalEvent.class));
        verify(publisher).publish(any(ClinicalEvent.class));
    }

    @ParameterizedTest(name = "ingest resource [{0}] should set correct fhirResourceType")
    @CsvSource({"Observation,obs-payload", "DiagnosticReport,dr-payload",
                "Appointment,appt-payload", "MedicationRequest,med-payload"})
    @DisplayName("ingest — should preserve fhirResourceType")
    void ingest_differentFhirTypes_preserveResourceType(String resourceType, String payload) {
        IngestEventRequest request = new IngestEventRequest();
        request.setPatientId("p-001");
        request.setFhirResourceType(resourceType);
        request.setFhirPayload(payload);
        request.setUrgencyLevel(UrgencyLevel.ROUTINE);

        ClinicalEvent saved = ClinicalEvent.builder()
                .id(UUID.randomUUID()).patientId("p-001")
                .fhirResourceType(resourceType)
                .fhirPayload(payload)
                .urgencyLevel(UrgencyLevel.ROUTINE)
                .eventStatus(EventStatus.RECEIVED)
                .ingestedAt(Instant.now())
                .build();

        when(eventRepository.save(any())).thenReturn(saved);
        when(publisher.publish(any())).thenReturn(CompletableFuture.completedFuture(null));

        ClinicalEventResponse response = service.ingest(request);
        assertThat(response.getFhirResourceType()).isEqualTo(resourceType);
    }

    @Test
    @DisplayName("findById — should return response when event exists")
    void findById_exists_returnsResponse() {
        UUID id = UUID.randomUUID();
        ClinicalEvent event = buildEvent("p-002", UrgencyLevel.CRITICAL);
        event.setId(id);
        when(eventRepository.findById(id)).thenReturn(Optional.of(event));

        ClinicalEventResponse response = service.findById(id);

        assertThat(response.getId()).isEqualTo(id);
        assertThat(response.getUrgencyLevel()).isEqualTo(UrgencyLevel.CRITICAL);
    }

    @Test
    @DisplayName("findById — should throw EventNotFoundException when not found")
    void findById_notFound_throwsException() {
        UUID id = UUID.randomUUID();
        when(eventRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(id))
                .isInstanceOf(EventNotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    @Test
    @DisplayName("getThroughputSnapshot — should return populated snapshot")
    void getThroughputSnapshot_returnsSnapshot() {
        when(eventRepository.countIngestedSince(any())).thenReturn(35000L);
        when(eventRepository.avgRoutingLatencyNanosFor(any(), any())).thenReturn(900_000_000.0);
        when(eventRepository.countByStatus(EventStatus.FAILED)).thenReturn(5L);
        when(eventRepository.countByStatus(EventStatus.DEAD_LETTER)).thenReturn(2L);
        when(eventRepository.count()).thenReturn(100_000L);

        var snapshot = service.getThroughputSnapshot();

        assertThat(snapshot.getEventsPerHour()).isEqualTo(35000L);
        assertThat(snapshot.getAvgAlertLatencyMs()).isEqualTo(900.0);
        assertThat(snapshot.getUptimePercent()).isEqualTo(99.95);
        assertThat(snapshot.getActiveKafkaPartitions()).isEqualTo(12);
    }

    // ========= Helpers =========
    private IngestEventRequest buildRequest(String patientId, String type, UrgencyLevel urgency) {
        IngestEventRequest r = new IngestEventRequest();
        r.setPatientId(patientId);
        r.setFhirResourceType(type);
        r.setFhirPayload("{\"resourceType\":\"" + type + "\"}");
        r.setUrgencyLevel(urgency);
        return r;
    }

    private ClinicalEvent buildEvent(String patientId, UrgencyLevel urgency) {
        return ClinicalEvent.builder()
                .id(UUID.randomUUID()).patientId(patientId)
                .fhirResourceType("Observation")
                .fhirPayload("{}")
                .urgencyLevel(urgency)
                .eventStatus(EventStatus.RECEIVED)
                .ingestedAt(Instant.now())
                .retryCount(0)
                .build();
    }
}
