
package com.beanstack.qure.ai.api.dto;

import java.util.List;

public record ConsultationSummaryContent(
        String chiefComplaintSummary,
        String clinicalHistorySummary,
        String examinationFindingsSummary,
        List<String> documentedDiagnoses,
        String vitalsSummary,
        String treatmentPlanSummary,
        String prescriptionSummary,
        String followUpInstructionsSummary,
        List<String> missingInformation,
        List<String> uncertainties
) {
    public ConsultationSummaryContent {
        documentedDiagnoses = documentedDiagnoses == null
                ? List.of() : List.copyOf(documentedDiagnoses);

        missingInformation = missingInformation == null
                ? List.of() : List.copyOf(missingInformation);

        uncertainties = uncertainties == null
                ? List.of() : List.copyOf(uncertainties);
    }
}
