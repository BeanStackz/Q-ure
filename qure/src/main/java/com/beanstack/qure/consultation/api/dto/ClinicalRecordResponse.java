
package com.beanstack.qure.consultation.api.dto;

import java.util.List;
import java.util.UUID;

public record ClinicalRecordResponse(
        UUID consultationId,
        ClinicalNoteResponse clinicalNote,
        List<ConsultationDiagnosisResponse> diagnoses
) {
}
