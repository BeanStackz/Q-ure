package com.beanstack.qure.ai.patienthistory;

import com.beanstack.qure.ai.application.AiTokenUsage;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.UUID;

public record PatientHistorySummaryDraft(
        UUID generationId,
        UUID patientProfileId,
        String sourceFingerprint,
        String promptVersion,
        PatientHistorySummaryContent content,
        @JsonIgnore AiTokenUsage tokenUsage
) {}
