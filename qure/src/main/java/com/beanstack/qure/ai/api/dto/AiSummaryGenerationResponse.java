package com.beanstack.qure.ai.api.dto;

import com.beanstack.qure.ai.domain.AiGenerationStatus;
import com.beanstack.qure.ai.domain.AiReviewStatus;
import com.beanstack.qure.ai.domain.AiSummaryType;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public record AiSummaryGenerationResponse(
        UUID generationId,
        AiSummaryType summaryType,
        UUID consultationId,
        AiGenerationStatus generationStatus,
        AiReviewStatus reviewStatus,
        JsonNode summaryContent,
        String modelName,
        String promptVersion,
        Instant createdAt,
        Instant completedAt
) {
}