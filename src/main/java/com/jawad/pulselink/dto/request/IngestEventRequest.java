package com.jawad.pulselink.dto.request;

import com.jawad.pulselink.domain.event.UrgencyLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class IngestEventRequest {

    @NotBlank(message = "patientId is required")
    private String patientId;

    @NotBlank(message = "fhirResourceType is required")
    @Pattern(
        regexp = "Observation|DiagnosticReport|Appointment|MedicationRequest|AllergyIntolerance|Condition",
        message = "Unsupported FHIR R4 resource type"
    )
    private String fhirResourceType;

    @NotBlank(message = "fhirPayload is required")
    private String fhirPayload;

    @NotNull(message = "urgencyLevel is required")
    private UrgencyLevel urgencyLevel;

    private String targetPhysicianId;

    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }

    public String getFhirResourceType() { return fhirResourceType; }
    public void setFhirResourceType(String fhirResourceType) { this.fhirResourceType = fhirResourceType; }

    public String getFhirPayload() { return fhirPayload; }
    public void setFhirPayload(String fhirPayload) { this.fhirPayload = fhirPayload; }

    public UrgencyLevel getUrgencyLevel() { return urgencyLevel; }
    public void setUrgencyLevel(UrgencyLevel urgencyLevel) { this.urgencyLevel = urgencyLevel; }

    public String getTargetPhysicianId() { return targetPhysicianId; }
    public void setTargetPhysicianId(String targetPhysicianId) { this.targetPhysicianId = targetPhysicianId; }
}
