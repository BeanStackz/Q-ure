package com.beanstack.qure.consultation.api.dto;

import com.beanstack.qure.consultation.domain.ConsultationStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PatientConsultationDetailResponse(
        UUID consultationId,
        UUID appointmentId,

        String doctorName,
        String doctorSpecialization,

        ConsultationStatus status,
        Instant startedAt,
        Instant completedAt,

        ClinicalNoteResponse clinicalNote,
        List<ConsultationDiagnosisResponse> diagnoses,
        ConsultationVitalsResponse vitals,
        PrescriptionResponse prescription,

        List<PatientClinicalAmendmentResponse> amendments
) {
}