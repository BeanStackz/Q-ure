package com.beanstack.qure.ai.patienthistory;

import com.beanstack.qure.ai.context.ConsultationAiContext;
import com.beanstack.qure.ai.context.PatientHistoryAiContext;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PatientHistoryModelInputMapper {

    public PatientHistoryModelInput map(PatientHistoryAiContext context) {

        List<PatientHistoryModelInput.Visit> visits =
                context.sources().stream()
                        .map(source -> mapVisit(source.context()))
                        .toList();

        return new PatientHistoryModelInput(
                context.totalCompletedConsultations(),
                visits.size(),
                context.truncated(),
                visits
        );
    }

    private PatientHistoryModelInput.Visit mapVisit(
            ConsultationAiContext context
    ) {
        var note = context.clinicalNote();

        var diagnoses = context.diagnoses().stream()
                .map(diagnosis -> new PatientHistoryModelInput.Diagnosis(
                        diagnosis.diagnosisName(),
                        diagnosis.diagnosisCode(),
                        diagnosis.codeSystem(),
                        diagnosis.diagnosisType(),
                        diagnosis.clinicalNotes(),
                        diagnosis.createdAt()
                ))
                .toList();

        var vitals = context.vitals() == null
                ? null
                : new PatientHistoryModelInput.Vitals(
                        context.vitals().systolicBp(),
                        context.vitals().diastolicBp(),
                        context.vitals().heartRate(),
                        context.vitals().temperatureCelsius(),
                        context.vitals().respiratoryRate(),
                        context.vitals().oxygenSaturation(),
                        context.vitals().heightCm(),
                        context.vitals().weightKg(),
                        context.vitals().bmi(),
                        context.vitals().recordedAt()
                );

        var prescription = mapPrescription(context);

        var amendments = context.amendments().stream()
                .map(amendment -> new PatientHistoryModelInput.Amendment(
                        amendment.targetType(),
                        amendment.amendmentText(),
                        amendment.reason(),
                        amendment.createdAt()
                ))
                .toList();

        return new PatientHistoryModelInput.Visit(
                context.startedAt(),
                note == null ? null : note.chiefComplaint(),
                note == null ? null : note.historyOfPresentIllness(),
                note == null ? null : note.examinationNotes(),
                note == null ? null : note.assessment(),
                note == null ? null : note.treatmentPlan(),
                note == null ? null : note.followUpInstructions(),
                diagnoses,
                vitals,
                prescription,
                amendments
        );
    }

    private PatientHistoryModelInput.HistoricalPrescription mapPrescription(
            ConsultationAiContext context
    ) {
        var prescription = context.prescription();

        if (prescription == null
                || !"FINALIZED".equals(prescription.status())) {
            return null;
        }

        var items = prescription.items().stream()
                .map(item -> new PatientHistoryModelInput.PrescriptionItem(
                        item.medicineName(),
                        item.strength(),
                        item.dosage(),
                        item.route(),
                        item.frequency(),
                        item.durationDays(),
                        item.quantity(),
                        item.instructions()
                ))
                .toList();

        return new PatientHistoryModelInput.HistoricalPrescription(
                "HISTORICAL_FINALIZED",
                prescription.createdAt(),
                prescription.finalizedAt(),
                items
        );
    }
}