package com.beanstack.qure.ai.context;

import java.util.List;
import java.util.UUID;

public record PatientHistoryAiContext(
        UUID patientProfileId,
        UUID doctorProfileId,
        int totalCompletedConsultations,
        boolean truncated,
        String sourceFingerprint,
        List<SourceConsultation> sources
) {
    public PatientHistoryAiContext {
        sources = sources == null ? List.of() : List.copyOf(sources);
    }

    public record SourceConsultation(
            UUID consultationId,
            String sourceFingerprint,
            ConsultationAiContext context
    ) {}
}