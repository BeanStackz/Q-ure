package com.beanstack.qure.ai.patienthistory;

import java.util.List;

public record PatientHistorySummaryContent(
        String overview,
        List<String> documentedConditions,
        String chronologicalClinicalCourse,
        List<String> recurringDocumentedFindings,
        String historicalTreatments,
        String finalizedPrescriptionHistory,
        String followUpHistory,
        List<String> missingInformation,
        List<String> uncertainties
) {
    public PatientHistorySummaryContent {
        documentedConditions = documentedConditions == null
                ? List.of() : List.copyOf(documentedConditions);
        recurringDocumentedFindings = recurringDocumentedFindings == null
                ? List.of() : List.copyOf(recurringDocumentedFindings);
        missingInformation = missingInformation == null
                ? List.of() : List.copyOf(missingInformation);
        uncertainties = uncertainties == null
                ? List.of() : List.copyOf(uncertainties);
    }
}