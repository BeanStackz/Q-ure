
package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.config.NotificationProperties;
import com.beanstack.qure.notification.domain.NotificationDeliveryAttempt;
import com.beanstack.qure.notification.domain.NotificationOutbox;
import com.beanstack.qure.notification.domain.NotificationStatus;
import com.beanstack.qure.notification.infrastructure.NotificationDeliveryAttemptRepository;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "app.notification.worker.enabled",
        havingValue = "true"
)
public class NotificationLeaseRecoveryService {

    private static final String ERROR_CODE = "WORKER_LEASE_EXPIRED";

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationDeliveryAttemptRepository attemptRepository;
    private final NotificationRetryPolicy retryPolicy;
    private final NotificationProperties properties;
    private final NotificationMetrics metrics;

    @Scheduled(
            fixedDelayString =
                    "${app.notification.worker.recovery-interval-ms:30000}"
    )
    @Transactional
    public void recoverExpiredJobs() {

        long startedAt = System.nanoTime();

        OffsetDateTime now = OffsetDateTime.now();

        OffsetDateTime cutoff = now.minusMinutes(
                properties.leaseTimeoutMinutes()
        );

        try {
            List<UUID> expiredIds =
                    outboxRepository.findExpiredProcessingIds(
                            cutoff,
                            properties.batchSize()
                    );

            metrics.expiredLeases(expiredIds.size());

            int recovered = 0;

            for (UUID notificationId : expiredIds) {
                RecoveryOutcome outcome = recover(notificationId, now);

                switch (outcome) {
                    case RECOVERED -> {
                        recovered++;
                        metrics.recoveredLease();
                    }
                    case EXHAUSTED -> {
                        recovered++;
                        metrics.recoveredLease();
                        metrics.exhaustedJob();
                    }
                    case INVESTIGATION_REQUIRED -> {
                        recovered++;
                        metrics.recoveryError();
                    }
                    case SKIPPED -> {
                        // The notification no longer requires recovery.
                    }
                }
            }

            if (recovered > 0) {
                log.info(
                        "Processed {} of {} expired notification jobs",
                        recovered,
                        expiredIds.size()
                );
            }
        } finally {
            metrics.recoveryFinished(
                    Duration.ofNanos(System.nanoTime() - startedAt)
            );
        }
    }

    private RecoveryOutcome recover(
            UUID notificationId,
            OffsetDateTime now
    ) {

        NotificationOutbox notification = outboxRepository
                .findByIdForUpdate(notificationId)
                .orElse(null);

        if (notification == null) {
            return RecoveryOutcome.SKIPPED;
        }

        OffsetDateTime cutoff = now.minusMinutes(
                properties.leaseTimeoutMinutes()
        );

        if (notification.getStatus() != NotificationStatus.PROCESSING
                || notification.getLockedAt() == null
                || notification.getLockedAt().isAfter(cutoff)) {
            return RecoveryOutcome.SKIPPED;
        }

        List<NotificationDeliveryAttempt> attempts =
                attemptRepository.findAttemptsForNotificationUpdate(
                        notificationId,
                        PageRequest.of(0, 1)
                );

        if (attempts.isEmpty()) {
            log.error(
                    "Expired notification has no delivery attempt: {}",
                    notificationId
            );

            notification.markAsFailed(
                    "MISSING_DELIVERY_ATTEMPT",
                    "Processing notification has no corresponding attempt",
                    now
            );

            return RecoveryOutcome.INVESTIGATION_REQUIRED;
        }

        NotificationDeliveryAttempt attempt = attempts.get(0);

        attempt.markAsFailed(
                ERROR_CODE,
                "Worker did not complete before its processing lease expired",
                now
        );

        if (notification.getTotalAttempts()
                < notification.getMaxAttempts()) {

            OffsetDateTime nextAttemptAt = now.plus(
                    retryPolicy.calculateDelay(
                            notification.getTotalAttempts()
                    )
            );

            notification.scheduleRetry(
                    nextAttemptAt,
                    ERROR_CODE,
                    "Worker lease expired",
                    now
            );

            return RecoveryOutcome.RECOVERED;
        }

        notification.markAsFailed(
                ERROR_CODE,
                "Maximum attempts exhausted after worker lease expiry",
                now
        );

        return RecoveryOutcome.EXHAUSTED;
    }

    private enum RecoveryOutcome {
        RECOVERED,
        EXHAUSTED,
        INVESTIGATION_REQUIRED,
        SKIPPED
    }
}
