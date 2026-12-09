package com.beanstack.qure.ai.patienthistory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PatientHistoryModelInput(
        int totalCompletedConsultations,
        int includedConsultations,
        boolean historyTruncated,
        List<Visit> visits
) {
    public PatientHistoryModelInput {
        visits = visits == null ? List.of() : List.copyOf(visits);
    }

    public record Visit(
            Instant visitDate,
            String chiefComplaint,
            String historyOfPresentIllness,
            String examinationNotes,
            String assessment,
            String treatmentPlan,
            String followUpInstructions,
            List<Diagnosis> documentedDiagnoses,
            Vitals vitals,
            HistoricalPrescription historicalPrescription,
            List<Amendment> amendments
    ) {
        public Visit {
            documentedDiagnoses = documentedDiagnoses == null
                    ? List.of() : List.copyOf(documentedDiagnoses);
            amendments = amendments == null
                    ? List.of() : List.copyOf(amendments);
        }
    }

    public record Diagnosis(
            String name,
            String code,
            String codeSystem,
            String type,
            String clinicalNotes,
            Instant documentedAt
    ) {}

    public record Vitals(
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

    public record HistoricalPrescription(
            String status,
            Instant prescribedAt,
            Instant finalizedAt,
            List<PrescriptionItem> items
    ) {
        public HistoricalPrescription {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    public record PrescriptionItem(
            String medicineName,
            String strength,
            String dosage,
            String route,
            String frequency,
            Integer durationDays,
            Integer quantity,
            String instructions
    ) {}

    public record Amendment(
            String targetType,
            String amendmentText,
            String reason,
            Instant createdAt
    ) {}
}