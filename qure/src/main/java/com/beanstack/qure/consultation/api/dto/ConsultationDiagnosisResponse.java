
package com.beanstack.qure.consultation.api.dto;

import com.beanstack.qure.consultation.domain.DiagnosisCodeSystem;
import com.beanstack.qure.consultation.domain.DiagnosisType;

import java.time.Instant;
import java.util.UUID;

public record ConsultationDiagnosisResponse(
        UUID id,
        UUID consultationId,
        String diagnosisName,
        String diagnosisCode,
        DiagnosisCodeSystem codeSystem,
        DiagnosisType diagnosisType,
        String clinicalNotes,
        UUID createdByUserId,
        Instant createdAt
) {
}
