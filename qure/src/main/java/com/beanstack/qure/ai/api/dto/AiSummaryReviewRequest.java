package com.beanstack.qure.ai.api.dto;

import com.beanstack.qure.ai.domain.AiSummaryReviewDecision;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AiSummaryReviewRequest(
    
        @NotNull(message = "Review decision is required")
        AiSummaryReviewDecision decision,

        @Size(max = 1000, message = "Review reason cannot exceed 1000 characters")
        String reason
) {
}