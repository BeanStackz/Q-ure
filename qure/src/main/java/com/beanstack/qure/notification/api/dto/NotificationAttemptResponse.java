package com.beanstack.qure.notification.api.dto;

import com.beanstack.qure.notification.domain.DeliveryAttemptStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationAttemptResponse(
        UUID id,
        UUID notificationId,
        int attemptNumber,
        DeliveryAttemptStatus status,
        String providerMessageId,
        String errorCode,
        String errorMessage,
        OffsetDateTime startedAt,
        OffsetDateTime completedAt
) {
}