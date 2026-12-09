
package com.beanstack.qure.ai.context;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ConsultationAiContext(
        UUID consultationId,
        UUID patientProfileId,
        UUID doctorProfileId,
        Instant startedAt,
        Instant completedAt,

        ClinicalNoteContext clinicalNote,
        List<DiagnosisContext> diagnoses,
        VitalsContext vitals,
        PrescriptionContext prescription,
        List<AmendmentContext> amendments
) {

    public ConsultationAiContext {
        diagnoses = diagnoses == null ? List.of() : List.copyOf(diagnoses);
        amendments = amendments == null ? List.of() : List.copyOf(amendments);
    }

    public record ClinicalNoteContext(
            String chiefComplaint,
            String historyOfPresentIllness,
            String examinationNotes,
            String assessment,
            String treatmentPlan,
            String followUpInstructions
    ) {}

    public record DiagnosisContext(
            String diagnosisName,
            String diagnosisCode,
            String codeSystem,
            String diagnosisType,
            String clinicalNotes,
            Instant createdAt
    ) {}

    public record VitalsContext(
            Integer systolicBp,
            Integer diastolicBp,
            Integer heartRate,
            BigDecimal temperatureCelsius,
            Integer respiratoryRate,
            BigDecimal oxygenSaturation,
            BigDecimal heightCm,
            BigDecimal weightKg,
            BigDecimal bmi,
            Instant recordedAt
    ) {}

    public record PrescriptionContext(
            String status,
            Instant createdAt,
            Instant finalizedAt,
            List<PrescriptionItemContext> items
    ) {
        public PrescriptionContext {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    public record PrescriptionItemContext(
            String medicineName,
            String strength,
            String dosage,
            String route,
            String frequency,
            Integer durationDays,
            Integer quantity,
            String instructions
    ) {}

    public record AmendmentContext(
            String targetType,
            UUID targetRecordId,
            String amendmentText,
            String reason,
            Instant createdAt
    ) {}
}
