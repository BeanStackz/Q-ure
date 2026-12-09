package com.beanstack.qure.consultation.api.dto;

import com.beanstack.qure.consultation.domain.ClinicalAmendmentTargetType;

import java.time.Instant;
import java.util.UUID;

public record PatientClinicalAmendmentResponse(
        UUID id,
        ClinicalAmendmentTargetType targetType,
        UUID targetRecordId,
        String amendmentText,
        String reason,
        Instant createdAt
) {
}