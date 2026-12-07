package com.beanstack.qure.notification.application;

import java.util.Map;
import java.util.UUID;

public record ClaimedEmailNotification(
        UUID notificationId,
        UUID attemptId,
        String claimToken,
        int attemptNumber,
        String recipient,
        String subject,
        String templateKey,
        Map<String, Object> payload
) {
}