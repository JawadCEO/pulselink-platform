package com.jawad.pulselink.controller;

import com.jawad.pulselink.dto.request.IngestEventRequest;
import com.jawad.pulselink.dto.response.ClinicalEventResponse;
import com.jawad.pulselink.dto.response.ThroughputSnapshot;
import com.jawad.pulselink.service.impl.ClinicalEventService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/events")
public class ClinicalEventController {

    private final ClinicalEventService eventService;

    public ClinicalEventController(ClinicalEventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SYSTEM_ADMIN','ATTENDING_PHYSICIAN','RESIDENT_PHYSICIAN','CHARGE_NURSE','CLINICAL_PHARMACIST')")
    public ResponseEntity<ClinicalEventResponse> ingest(@Valid @RequestBody IngestEventRequest request) {
        ClinicalEventResponse response = eventService.ingest(request);
        return ResponseEntity
                .created(URI.create("/api/v1/events/" + response.getId()))
                .body(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SYSTEM_ADMIN','ATTENDING_PHYSICIAN','RESIDENT_PHYSICIAN','CHARGE_NURSE')")
    public ResponseEntity<ClinicalEventResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(eventService.findById(id));
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('SYSTEM_ADMIN','ATTENDING_PHYSICIAN','RESIDENT_PHYSICIAN','CHARGE_NURSE','PATIENT')")
    public ResponseEntity<Page<ClinicalEventResponse>> getByPatient(
            @PathVariable String patientId, Pageable pageable) {
        return ResponseEntity.ok(eventService.findByPatient(patientId, pageable));
    }

    @GetMapping("/metrics")
    @PreAuthorize("hasAnyRole('SYSTEM_ADMIN','ATTENDING_PHYSICIAN')")
    public ResponseEntity<ThroughputSnapshot> getMetrics() {
        return ResponseEntity.ok(eventService.getThroughputSnapshot());
    }
}
