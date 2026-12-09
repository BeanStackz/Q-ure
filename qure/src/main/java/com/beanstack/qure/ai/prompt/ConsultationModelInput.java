
package com.beanstack.qure.ai.prompt;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ConsultationModelInput(
        Instant consultationStartedAt,
        Instant consultationCompletedAt,
        ClinicalNoteInput clinicalNote,
        List<DiagnosisInput> diagnoses,
        VitalsInput vitals,
        PrescriptionInput prescription,
        List<AmendmentInput> amendments
) {
    public ConsultationModelInput {
        diagnoses = diagnoses == null ? List.of() : List.copyOf(diagnoses);
        amendments = amendments == null ? List.of() : List.copyOf(amendments);
    }

    public record ClinicalNoteInput(
            String chiefComplaint,
            String historyOfPresentIllness,
            String examinationNotes,
            String assessment,
            String treatmentPlan,
            String followUpInstructions
    ) {}

    public record DiagnosisInput(
            String diagnosisName,
            String diagnosisCode,
            String codeSystem,
            String diagnosisType,
            String clinicalNotes,
            Instant recordedAt
    ) {}

    public record VitalsInput(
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

    public record PrescriptionInput(
            String status,
            Instant createdAt,
            Instant finalizedAt,
            List<PrescriptionItemInput> items
    ) {
        public PrescriptionInput {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    public record PrescriptionItemInput(
            String medicineName,
            String strength,
            String dosage,
            String route,
            String frequency,
            Integer durationDays,
            Integer quantity,
            String instructions
    ) {}

    public record AmendmentInput(
            String targetType,
            String amendmentText,
            String reason,
            Instant recordedAt
    ) {}
}
