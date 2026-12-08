package com.beanstack.qure.notification.api.dto;

import com.beanstack.qure.notification.domain.NotificationStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationSummaryResponse(
        UUID id,
        String eventType,
        String recipientAddress,
        String channel,
        String templateKey,
        String subject,
        NotificationStatus status,
        int totalAttempts,
        int maxAttempts,
        OffsetDateTime scheduledAt,
        OffsetDateTime nextAttemptAt,
        OffsetDateTime sentAt,
        String lastErrorCode,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}