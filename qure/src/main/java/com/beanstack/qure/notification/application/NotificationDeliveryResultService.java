
package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.domain.NotificationDeliveryAttempt;
import com.beanstack.qure.notification.domain.NotificationOutbox;
import com.beanstack.qure.notification.infrastructure.NotificationDeliveryAttemptRepository;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationDeliveryResultService {

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationDeliveryAttemptRepository attemptRepository;

    @Transactional
    public void markAsSent(
            UUID notificationId,
            UUID attemptId,
            String providerMessageId
    ) {

        OffsetDateTime now = OffsetDateTime.now();

        NotificationOutbox notification = outboxRepository
                .findById(notificationId)
                .orElseThrow(() -> new IllegalStateException(
                        "Notification not found: " + notificationId
                ));

        NotificationDeliveryAttempt attempt = attemptRepository
                .findById(attemptId)
                .orElseThrow(() -> new IllegalStateException(
                        "Delivery attempt not found: " + attemptId
                ));

        notification.markAsSent(providerMessageId, now);
        attempt.markAsSent(providerMessageId, now);
    }

    @Transactional
    public void markAsFailed(
            UUID notificationId,
            UUID attemptId,
            String errorCode,
            String errorMessage
    ) {

        OffsetDateTime now = OffsetDateTime.now();

        NotificationOutbox notification = outboxRepository
                .findById(notificationId)
                .orElseThrow(() -> new IllegalStateException(
                        "Notification not found: " + notificationId
                ));

        NotificationDeliveryAttempt attempt = attemptRepository
                .findById(attemptId)
                .orElseThrow(() -> new IllegalStateException(
                        "Delivery attempt not found: " + attemptId
                ));

        notification.markAsFailed(errorCode, errorMessage, now);
        attempt.markAsFailed(errorCode, errorMessage, now);
    }
}
