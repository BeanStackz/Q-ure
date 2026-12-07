
package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.config.NotificationProperties;
import com.beanstack.qure.notification.domain.NotificationDeliveryAttempt;
import com.beanstack.qure.notification.domain.NotificationOutbox;
import com.beanstack.qure.notification.infrastructure.NotificationDeliveryAttemptRepository;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Scheduled(
            fixedDelayString =
                    "${app.notification.worker.recovery-interval-ms:30000}"
    )
    @Transactional
    public void recoverExpiredJobs() {

        OffsetDateTime now = OffsetDateTime.now();

        OffsetDateTime cutoff = now.minusMinutes(
                properties.leaseTimeoutMinutes()
        );

        List<UUID> expiredIds =
                outboxRepository.findExpiredProcessingIds(
                        cutoff,
                        properties.batchSize()
                );

        for (UUID notificationId : expiredIds) {
            recover(notificationId, now);
        }

        if (!expiredIds.isEmpty()) {
            log.info(
                    "Recovered {} expired notification jobs",
                    expiredIds.size()
            );
        }
    }

    private void recover(
            UUID notificationId,
            OffsetDateTime now
    ) {

        NotificationOutbox notification = outboxRepository
                .findByIdForUpdate(notificationId)
                .orElse(null);

        if (notification == null) {
            return;
        }

        if (notification.getStatus().name().equals("PROCESSING")
                && notification.getLockedAt() != null
                && !notification.getLockedAt().isAfter(
                        now.minusMinutes(properties.leaseTimeoutMinutes())
                )) {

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

                return;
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

            } else {

                notification.markAsFailed(
                        ERROR_CODE,
                        "Maximum attempts exhausted after worker lease expiry",
                        now
                );
            }
        }
    }
}
