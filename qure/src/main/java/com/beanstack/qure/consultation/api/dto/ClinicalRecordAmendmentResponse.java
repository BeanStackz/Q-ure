package com.beanstack.qure.consultation.api.dto;

import com.beanstack.qure.consultation.domain.ClinicalAmendmentTargetType;

import java.time.Instant;
import java.util.UUID;

public record ClinicalRecordAmendmentResponse(

        UUID id,
        UUID consultationId,
        ClinicalAmendmentTargetType targetType,
        UUID targetRecordId,
        String amendmentText,
        String reason,
        UUID authoredByUserId,
        Instant createdAt

) {
}