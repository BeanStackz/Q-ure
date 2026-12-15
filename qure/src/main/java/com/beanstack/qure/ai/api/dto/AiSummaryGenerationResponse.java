package com.beanstack.qure.ai.api.dto;

import com.beanstack.qure.ai.domain.AiGenerationStatus;
import com.beanstack.qure.ai.domain.AiReviewStatus;
import com.beanstack.qure.ai.domain.AiSummaryFreshnessStatus;
import com.beanstack.qure.ai.domain.AiSummaryType;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AiSummaryGenerationResponse(
        UUID generationId,
        AiSummaryType summaryType,
        UUID consultationId,
        AiGenerationStatus generationStatus,
        AiReviewStatus reviewStatus,
        JsonNode summaryContent,
        String errorCode,
        String modelName,
        String promptVersion,
        Instant createdAt,
        Instant completedAt,
        List<AiSummarySourceResponse> sources,
        AiSummaryFreshnessStatus freshnessStatus,
        Instant freshnessCheckedAt
) {
    public AiSummaryGenerationResponse {
        sources = sources == null ? List.of() : List.copyOf(sources);
    }
}