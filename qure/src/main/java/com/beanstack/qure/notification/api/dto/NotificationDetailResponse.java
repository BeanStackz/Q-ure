package com.beanstack.qure.notification.api.dto;

import com.beanstack.qure.notification.domain.NotificationStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationDetailResponse(
        UUID id,
        UUID recipientUserId,
        String eventType,
        String idempotencyKey,
        String recipientAddress,
        String channel,
        String templateKey,
        String subject,
        NotificationStatus status,
        int totalAttempts,
        int maxAttempts,
        OffsetDateTime scheduledAt,
        OffsetDateTime nextAttemptAt,
        OffsetDateTime lockedAt,
        String lockedBy,
        String providerMessageId,
        OffsetDateTime sentAt,
        String lastErrorCode,
        String lastErrorMessage,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}