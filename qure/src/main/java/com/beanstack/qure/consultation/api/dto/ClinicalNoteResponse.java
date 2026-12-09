
package com.beanstack.qure.consultation.api.dto;

import java.time.Instant;
import java.util.UUID;

public record ClinicalNoteResponse(
        UUID id,
        UUID consultationId,
        String chiefComplaint,
        String historyOfPresentIllness,
        String examinationNotes,
        String assessment,
        String treatmentPlan,
        String followUpInstructions,
        UUID createdByUserId,
        Instant createdAt,
        Instant updatedAt
) {
}
