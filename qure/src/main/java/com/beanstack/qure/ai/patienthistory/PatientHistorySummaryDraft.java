package com.beanstack.qure.ai.patienthistory;

import java.util.UUID;

public record PatientHistorySummaryDraft(
        UUID generationId,
        UUID patientProfileId,
        String sourceFingerprint,
        String promptVersion,
        PatientHistorySummaryContent content
) {}
