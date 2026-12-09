
package com.beanstack.qure.ai.context;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Component
public class ClinicalContextSanitizer {

    private static final int MAX_TOTAL_CHARACTERS = 20_000;

    private static final int MAX_NOTE_FIELD_LENGTH = 4_000;
    private static final int MAX_DIAGNOSES = 30;
    private static final int MAX_DIAGNOSIS_NOTES_LENGTH = 2_000;

    private static final int MAX_PRESCRIPTION_ITEMS = 50;
    private static final int MAX_PRESCRIPTION_FIELD_LENGTH = 500;

    private static final int MAX_AMENDMENTS = 30;
    private static final int MAX_AMENDMENT_TEXT_LENGTH = 3_000;
    private static final int MAX_AMENDMENT_REASON_LENGTH = 1_000;

    public ConsultationAiContext sanitize(
            ConsultationAiContext context
    ) {
        if (context == null) {
            throw new IllegalArgumentException(
                    "Consultation context cannot be null"
            );
        }

        CharacterCounter counter = new CharacterCounter();

        ConsultationAiContext.ClinicalNoteContext note =
                sanitizeClinicalNote(context.clinicalNote(), counter);

        List<ConsultationAiContext.DiagnosisContext> diagnoses =
                sanitizeDiagnoses(context.diagnoses(), counter);

        ConsultationAiContext.PrescriptionContext prescription =
                sanitizePrescription(context.prescription(), counter);

        List<ConsultationAiContext.AmendmentContext> amendments =
                sanitizeAmendments(context.amendments(), counter);

        return new ConsultationAiContext(
                context.consultationId(),
                context.patientProfileId(),
                context.doctorProfileId(),
                context.startedAt(),
                context.completedAt(),
                note,
                diagnoses,
                context.vitals(),
                prescription,
                amendments
        );
    }

    private ConsultationAiContext.ClinicalNoteContext
    sanitizeClinicalNote(
            ConsultationAiContext.ClinicalNoteContext note,
            CharacterCounter counter
    ) {
        if (note == null) {
            return null;
        }

        return new ConsultationAiContext.ClinicalNoteContext(
                clean(note.chiefComplaint(), MAX_NOTE_FIELD_LENGTH,
                        "Chief complaint", counter),
                clean(note.historyOfPresentIllness(),
                        MAX_NOTE_FIELD_LENGTH,
                        "History of present illness", counter),
                clean(note.examinationNotes(), MAX_NOTE_FIELD_LENGTH,
                        "Examination notes", counter),
                clean(note.assessment(), MAX_NOTE_FIELD_LENGTH,
                        "Assessment", counter),
                clean(note.treatmentPlan(), MAX_NOTE_FIELD_LENGTH,
                        "Treatment plan", counter),
                clean(note.followUpInstructions(),
                        MAX_NOTE_FIELD_LENGTH,
                        "Follow-up instructions", counter)
        );
    }

    private List<ConsultationAiContext.DiagnosisContext>
    sanitizeDiagnoses(
            List<ConsultationAiContext.DiagnosisContext> diagnoses,
            CharacterCounter counter
    ) {
        if (diagnoses.size() > MAX_DIAGNOSES) {
            throw tooLarge("Too many diagnoses in consultation context");
        }

        return diagnoses.stream()
                .map(diagnosis ->
                        new ConsultationAiContext.DiagnosisContext(
                                clean(diagnosis.diagnosisName(), 300,
                                        "Diagnosis name", counter),
                                clean(diagnosis.diagnosisCode(), 100,
                                        "Diagnosis code", counter),
                                clean(diagnosis.codeSystem(), 100,
                                        "Diagnosis code system", counter),
                                clean(diagnosis.diagnosisType(), 50,
                                        "Diagnosis type", counter),
                                clean(diagnosis.clinicalNotes(),
                                        MAX_DIAGNOSIS_NOTES_LENGTH,
                                        "Diagnosis notes", counter),
                                diagnosis.createdAt()
                        ))
                .toList();
    }

    private ConsultationAiContext.PrescriptionContext
    sanitizePrescription(
            ConsultationAiContext.PrescriptionContext prescription,
            CharacterCounter counter
    ) {
        if (prescription == null) {
            return null;
        }

        if (prescription.items().size() > MAX_PRESCRIPTION_ITEMS) {
            throw tooLarge("Too many prescription items in context");
        }

        List<ConsultationAiContext.PrescriptionItemContext> items =
                prescription.items().stream()
                        .map(item ->
                                new ConsultationAiContext.PrescriptionItemContext(
                                        clean(item.medicineName(),
                                                MAX_PRESCRIPTION_FIELD_LENGTH,
                                                "Medicine name", counter),
                                        clean(item.strength(),
                                                MAX_PRESCRIPTION_FIELD_LENGTH,
                                                "Medicine strength", counter),
                                        clean(item.dosage(),
                                                MAX_PRESCRIPTION_FIELD_LENGTH,
                                                "Medicine dosage", counter),
                                        clean(item.route(),
                                                MAX_PRESCRIPTION_FIELD_LENGTH,
                                                "Medicine route", counter),
                                        clean(item.frequency(),
                                                MAX_PRESCRIPTION_FIELD_LENGTH,
                                                "Medicine frequency", counter),
                                        item.durationDays(),
                                        item.quantity(),
                                        clean(item.instructions(),
                                                MAX_PRESCRIPTION_FIELD_LENGTH,
                                                "Prescription instructions",
                                                counter)
                                ))
                        .toList();

        return new ConsultationAiContext.PrescriptionContext(
                clean(prescription.status(), 50,
                        "Prescription status", counter),
                prescription.createdAt(),
                prescription.finalizedAt(),
                items
        );
    }

    private List<ConsultationAiContext.AmendmentContext>
    sanitizeAmendments(
            List<ConsultationAiContext.AmendmentContext> amendments,
            CharacterCounter counter
    ) {
        if (amendments.size() > MAX_AMENDMENTS) {
            throw tooLarge("Too many amendments in consultation context");
        }

        return amendments.stream()
                .map(amendment ->
                        new ConsultationAiContext.AmendmentContext(
                                clean(amendment.targetType(), 50,
                                        "Amendment target type", counter),
                                amendment.targetRecordId(),
                                clean(amendment.amendmentText(),
                                        MAX_AMENDMENT_TEXT_LENGTH,
                                        "Amendment text", counter),
                                clean(amendment.reason(),
                                        MAX_AMENDMENT_REASON_LENGTH,
                                        "Amendment reason", counter),
                                amendment.createdAt()
                        ))
                .toList();
    }

    private String clean(
            String value,
            int maxLength,
            String fieldName,
            CharacterCounter counter
    ) {
        if (value == null) {
            return null;
        }

        String normalized = value
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .strip();

        StringBuilder cleaned = new StringBuilder();

        normalized.codePoints().forEach(codePoint -> {
            if (Character.isISOControl(codePoint)
                    && codePoint != '\n'
                    && codePoint != '\t') {
                cleaned.append(' ');
            } else {
                cleaned.appendCodePoint(codePoint);
            }
        });

        String result = cleaned.toString().strip();

        if (result.length() > maxLength) {
            throw tooLarge(
                    fieldName + " exceeds the permitted length"
            );
        }

        counter.add(result.length());

        return result.isBlank() ? null : result;
    }

    private ResponseStatusException tooLarge(String message) {
        return new ResponseStatusException(
                HttpStatus.CONTENT_TOO_LARGE,
                message
        );
    }

    private static class CharacterCounter {

        private int total;

        void add(int length) {
            total += length;

            if (total > MAX_TOTAL_CHARACTERS) {
                throw new ResponseStatusException(
                        HttpStatus.CONTENT_TOO_LARGE,
                        "Clinical context exceeds the permitted total size"
                );
            }
        }
    }
}
