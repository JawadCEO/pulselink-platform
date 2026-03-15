package com.jawad.pulselink.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jawad.pulselink.domain.event.EventStatus;
import com.jawad.pulselink.domain.event.UrgencyLevel;
import com.jawad.pulselink.dto.request.IngestEventRequest;
import com.jawad.pulselink.dto.response.ClinicalEventResponse;
import com.jawad.pulselink.dto.response.ThroughputSnapshot;
import com.jawad.pulselink.service.impl.ClinicalEventService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClinicalEventController.class)
@DisplayName("ClinicalEventController — REST Tests")
class ClinicalEventControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean  private ClinicalEventService eventService;

    @Test
    @WithMockUser(roles = "ATTENDING_PHYSICIAN")
    @DisplayName("POST /api/v1/events — valid CRITICAL event returns 201")
    void ingest_criticalEvent_returns201() throws Exception {
        IngestEventRequest request = new IngestEventRequest();
        request.setPatientId("patient-alpha");
        request.setFhirResourceType("Observation");
        request.setFhirPayload("{\"resourceType\":\"Observation\",\"status\":\"final\"}");
        request.setUrgencyLevel(UrgencyLevel.CRITICAL);
        request.setTargetPhysicianId("dr-johnson-001");

        ClinicalEventResponse response = ClinicalEventResponse.builder()
                .id(UUID.randomUUID()).patientId("patient-alpha")
                .fhirResourceType("Observation")
                .eventStatus(EventStatus.RECEIVED)
                .urgencyLevel(UrgencyLevel.CRITICAL)
                .targetPhysicianId("dr-johnson-001")
                .kafkaTopic("pulselink.alerts")
                .ingestedAt(Instant.now())
                .build();

        when(eventService.ingest(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/events")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientId").value("patient-alpha"))
                .andExpect(jsonPath("$.urgencyLevel").value("CRITICAL"))
                .andExpect(jsonPath("$.eventStatus").value("RECEIVED"));
    }

    @Test
    @WithMockUser(roles = "ATTENDING_PHYSICIAN")
    @DisplayName("POST /api/v1/events — missing urgencyLevel returns 400")
    void ingest_missingUrgency_returns400() throws Exception {
        IngestEventRequest request = new IngestEventRequest();
        request.setPatientId("patient-beta");
        request.setFhirResourceType("Observation");
        request.setFhirPayload("{}");
        // urgencyLevel intentionally missing

        mockMvc.perform(post("/api/v1/events")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.platform").value("PulseLink"));
    }

    @Test
    @DisplayName("POST /api/v1/events — unauthenticated returns 403")
    void ingest_unauthenticated_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    @DisplayName("GET /api/v1/events/metrics — returns throughput snapshot")
    void getMetrics_systemAdmin_returnsSnapshot() throws Exception {
        ThroughputSnapshot snapshot = ThroughputSnapshot.builder()
                .eventsPerHour(35000L).avgAlertLatencyMs(850.0)
                .p99AlertLatencyMs(1100.0).uptimePercent(99.95)
                .activeKafkaPartitions(12).activeConsumerGroups(3).build();

        when(eventService.getThroughputSnapshot()).thenReturn(snapshot);

        mockMvc.perform(get("/api/v1/events/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventsPerHour").value(35000))
                .andExpect(jsonPath("$.p99AlertLatencyMs").value(1100.0))
                .andExpect(jsonPath("$.activeKafkaPartitions").value(12))
                .andExpect(jsonPath("$.uptimePercent").value(99.95));
    }
}
