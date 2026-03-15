package com.jawad.pulselink.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jawad.pulselink.domain.event.UrgencyLevel;
import com.jawad.pulselink.dto.request.IngestEventRequest;
import com.jawad.pulselink.dto.request.LoginRequest;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Full integration test — runs with H2 in-memory DB + embedded Kafka.
 * Tests the entire flow: login → ingest event → check status → metrics.
 * Run this in IntelliJ with no Docker needed.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 3,
    topics = {"pulselink.alerts", "pulselink.events", "pulselink.records", "pulselink.dlq"})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("PulseLink — Full Integration Tests")
class ClinicalEventIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private static String jwtToken;
    private static String createdEventId;

    @Test
    @Order(1)
    @DisplayName("1. POST /api/auth/token — login as physician gets JWT")
    void step1_login_returnsJwt() throws Exception {
        LoginRequest login = new LoginRequest();
        login.setUsername("dr.johnson");
        login.setPassword("PulseLink2024!");

        MvcResult result = mockMvc.perform(post("/api/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.grantedRoles", hasItem("ROLE_ATTENDING_PHYSICIAN")))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        jwtToken = objectMapper.readTree(body).get("accessToken").asText();
        System.out.println("✅ JWT obtained: " + jwtToken.substring(0, 30) + "...");
    }

    @Test
    @Order(2)
    @DisplayName("2. POST /api/v1/events — ingest CRITICAL observation")
    void step2_ingestCriticalEvent_returns201() throws Exception {
        Assertions.assertNotNull(jwtToken, "JWT from step 1 required");

        IngestEventRequest request = new IngestEventRequest();
        request.setPatientId("patient-alpha-001");
        request.setFhirResourceType("Observation");
        request.setFhirPayload("{\"resourceType\":\"Observation\",\"status\":\"final\",\"code\":{\"text\":\"Blood Pressure\"},\"valueQuantity\":{\"value\":180,\"unit\":\"mmHg\"}}");
        request.setUrgencyLevel(UrgencyLevel.CRITICAL);
        request.setTargetPhysicianId("dr-johnson-001");

        MvcResult result = mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.patientId").value("patient-alpha-001"))
                .andExpect(jsonPath("$.urgencyLevel").value("CRITICAL"))
                .andExpect(jsonPath("$.eventStatus").value("RECEIVED"))
                .andExpect(header().string("Location", containsString("/api/v1/events/")))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        createdEventId = objectMapper.readTree(body).get("id").asText();
        System.out.println("✅ Event created: " + createdEventId);
    }

    @Test
    @Order(3)
    @DisplayName("3. GET /api/v1/events/{id} — retrieve the created event")
    void step3_getEventById_returnsEvent() throws Exception {
        Assertions.assertNotNull(createdEventId, "Event ID from step 2 required");

        mockMvc.perform(get("/api/v1/events/" + createdEventId)
                        .header("Authorization", "Bearer " + jwtToken))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdEventId))
                .andExpect(jsonPath("$.urgencyLevel").value("CRITICAL"))
                .andExpect(jsonPath("$.targetPhysicianId").value("dr-johnson-001"));
    }

    @Test
    @Order(4)
    @DisplayName("4. POST /api/v1/events — ingest ROUTINE DiagnosticReport")
    void step4_ingestRoutineEvent_routes_to_events_topic() throws Exception {
        IngestEventRequest request = new IngestEventRequest();
        request.setPatientId("patient-beta-002");
        request.setFhirResourceType("DiagnosticReport");
        request.setFhirPayload("{\"resourceType\":\"DiagnosticReport\",\"status\":\"final\"}");
        request.setUrgencyLevel(UrgencyLevel.ROUTINE);

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.urgencyLevel").value("ROUTINE"));
    }

    @Test
    @Order(5)
    @DisplayName("5. GET /api/v1/events/patient/{id} — paginated patient history")
    void step5_getPatientHistory_returnsList() throws Exception {
        mockMvc.perform(get("/api/v1/events/patient/patient-alpha-001")
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].patientId").value("patient-alpha-001"));
    }

    @Test
    @Order(6)
    @DisplayName("6. GET /api/v1/events/metrics — throughput snapshot")
    void step6_getMetrics_returnsSnapshot() throws Exception {
        mockMvc.perform(get("/api/v1/events/metrics")
                        .header("Authorization", "Bearer " + jwtToken))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeKafkaPartitions").value(12))
                .andExpect(jsonPath("$.uptimePercent").value(99.95));
    }

    @Test
    @Order(7)
    @DisplayName("7. POST /api/v1/events — no token returns 403")
    void step7_noToken_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(8)
    @DisplayName("8. POST /api/v1/events — missing urgencyLevel returns 400")
    void step8_missingField_returns400() throws Exception {
        IngestEventRequest bad = new IngestEventRequest();
        bad.setPatientId("patient-x");
        bad.setFhirResourceType("Observation");
        bad.setFhirPayload("{}");
        // urgencyLevel missing on purpose

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.platform").value("PulseLink"))
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    @Order(9)
    @DisplayName("9. GET /actuator/health — app is UP")
    void step9_healthCheck_returnsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
