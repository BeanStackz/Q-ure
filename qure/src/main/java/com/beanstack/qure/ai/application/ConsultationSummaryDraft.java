package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.api.dto.ConsultationSummaryContent;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.UUID;

public record ConsultationSummaryDraft(
        UUID generationId,
        UUID consultationId,
        String sourceFingerprint,
        String promptVersion,
        ConsultationSummaryContent content,
        @JsonIgnore AiTokenUsage tokenUsage
) {
}