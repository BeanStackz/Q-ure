package com.beanstack.qure.ai.api.dto;

import java.time.Instant;
import java.util.UUID;

public record AiSummarySourceResponse(
        UUID consultationId,
        String sourceFingerprint,
        Instant capturedAt
) {
}