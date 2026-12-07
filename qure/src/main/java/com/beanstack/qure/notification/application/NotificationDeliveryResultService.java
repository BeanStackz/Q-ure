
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
    private final NotificationRetryPolicy retryPolicy;

    @Transactional
    public void markAsSent(
            UUID notificationId,
            UUID attemptId,
            String claimToken,
            String providerMessageId
    ) {

        OffsetDateTime now = OffsetDateTime.now();

        NotificationOutbox notification = outboxRepository
                .findByIdForUpdate(notificationId)
                .orElseThrow(() -> new IllegalStateException(
                        "Notification not found: " + notificationId
                ));

        if (!notification.isOwnedBy(claimToken)) {
            throw new IllegalStateException(
                    "Notification claim has expired or been replaced"
            );
        }

        NotificationDeliveryAttempt attempt = attemptRepository
                .findById(attemptId)
                .orElseThrow(() -> new IllegalStateException(
                        "Delivery attempt not found: " + attemptId
                ));

        notification.markAsSent(providerMessageId, now);
        attempt.markAsSent(providerMessageId, now);
    }

    @Transactional
    public void markAsCancelled(
            UUID notificationId,
            UUID attemptId,
            String claimToken,
            String reasonCode,
            String reasonMessage
    ) {
        OffsetDateTime now = OffsetDateTime.now();

        NotificationOutbox notification = outboxRepository
                .findByIdForUpdate(notificationId)
                .orElseThrow(() -> new IllegalStateException(
                        "Notification not found: " + notificationId
                ));

        if (!notification.isOwnedBy(claimToken)) {
            throw new IllegalStateException(
                    "Notification claim has expired or been replaced"
            );
        }

        NotificationDeliveryAttempt attempt = attemptRepository
                .findById(attemptId)
                .orElseThrow(() -> new IllegalStateException(
                        "Delivery attempt not found: " + attemptId
                ));

        attempt.markAsFailed(reasonCode, reasonMessage, now);
        notification.markAsCancelled(reasonCode, reasonMessage, now);
    }

    @Transactional
    public void handleFailure(
            UUID notificationId,
            UUID attemptId,
            String claimToken,
            String errorCode,
            String errorMessage,
            boolean retryable
    ) {

        OffsetDateTime now = OffsetDateTime.now();

        NotificationOutbox notification = outboxRepository
                .findByIdForUpdate(notificationId)
                .orElseThrow(() -> new IllegalStateException(
                        "Notification not found: " + notificationId
                ));

        if (!notification.isOwnedBy(claimToken)) {
            throw new IllegalStateException(
                    "Notification claim has expired or been replaced"
            );
        }

        NotificationDeliveryAttempt attempt = attemptRepository
                .findById(attemptId)
                .orElseThrow(() -> new IllegalStateException(
                        "Delivery attempt not found: " + attemptId
                ));

        attempt.markAsFailed(errorCode, errorMessage, now);

        if (retryable && notification.getTotalAttempts()
                < notification.getMaxAttempts()) {

            OffsetDateTime nextAttemptAt = now.plus(
                    retryPolicy.calculateDelay(
                            notification.getTotalAttempts()
                    )
            );

            notification.scheduleRetry(
                    nextAttemptAt,
                    errorCode,
                    errorMessage,
                    now
            );

        } else {

            notification.markAsFailed(
                    errorCode,
                    errorMessage,
                    now
            );
        }
    }
}
