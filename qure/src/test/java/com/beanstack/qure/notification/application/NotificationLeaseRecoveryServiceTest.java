package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.config.NotificationProperties;
import com.beanstack.qure.notification.domain.NotificationDeliveryAttempt;
import com.beanstack.qure.notification.domain.NotificationOutbox;
import com.beanstack.qure.notification.domain.NotificationStatus;
import com.beanstack.qure.notification.infrastructure.NotificationDeliveryAttemptRepository;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationLeaseRecoveryServiceTest {

    private final NotificationOutboxRepository outboxRepository =
            mock(NotificationOutboxRepository.class);
    private final NotificationDeliveryAttemptRepository attemptRepository =
            mock(NotificationDeliveryAttemptRepository.class);
    private final NotificationRetryPolicy retryPolicy =
            mock(NotificationRetryPolicy.class);
    private final NotificationMetrics metrics =
            mock(NotificationMetrics.class);
    private final NotificationLeaseRecoveryService service =
            new NotificationLeaseRecoveryService(
                    outboxRepository,
                    attemptRepository,
                    retryPolicy,
                    new NotificationProperties(true, 10, 1000, 5, 1),
                    metrics
            );

    @Test
    void retriesExpiredJobAndRecordsRecoveryMetrics() {
        UUID notificationId = UUID.randomUUID();
        NotificationOutbox notification = expiredNotification(2, 5);
        NotificationDeliveryAttempt attempt =
                mock(NotificationDeliveryAttempt.class);
        arrangeExpiredJob(notificationId, notification, List.of(attempt));
        when(retryPolicy.calculateDelay(2))
                .thenReturn(Duration.ofSeconds(30));

        service.recoverExpiredJobs();

        verify(attempt).markAsFailed(
                eq("WORKER_LEASE_EXPIRED"),
                eq("Worker did not complete before its processing lease expired"),
                any(OffsetDateTime.class)
        );
        verify(notification).scheduleRetry(
                any(OffsetDateTime.class),
                eq("WORKER_LEASE_EXPIRED"),
                eq("Worker lease expired"),
                any(OffsetDateTime.class)
        );
        verify(metrics).expiredLeases(1);
        verify(metrics).recoveredLease();
        verify(metrics, never()).exhaustedJob();
        verify(metrics, never()).recoveryError();
        verify(metrics).recoveryFinished(any(Duration.class));
    }

    @Test
    void marksJobFailedAndRecordsExhaustedOutcome() {
        UUID notificationId = UUID.randomUUID();
        NotificationOutbox notification = expiredNotification(5, 5);
        NotificationDeliveryAttempt attempt =
                mock(NotificationDeliveryAttempt.class);
        arrangeExpiredJob(notificationId, notification, List.of(attempt));

        service.recoverExpiredJobs();

        verify(notification).markAsFailed(
                eq("WORKER_LEASE_EXPIRED"),
                eq("Maximum attempts exhausted after worker lease expiry"),
                any(OffsetDateTime.class)
        );
        verify(metrics).recoveredLease();
        verify(metrics).exhaustedJob();
        verify(metrics, never()).recoveryError();
    }

    @Test
    void marksMissingAttemptForInvestigation() {
        UUID notificationId = UUID.randomUUID();
        NotificationOutbox notification = expiredNotification(1, 5);
        arrangeExpiredJob(notificationId, notification, List.of());

        service.recoverExpiredJobs();

        verify(notification).markAsFailed(
                eq("MISSING_DELIVERY_ATTEMPT"),
                eq("Processing notification has no corresponding attempt"),
                any(OffsetDateTime.class)
        );
        verify(metrics).recoveryError();
        verify(metrics, never()).recoveredLease();
        verify(metrics).recoveryFinished(any(Duration.class));
    }

    @Test
    void skipsNotificationThatNoLongerHasAnExpiredProcessingLease() {
        UUID notificationId = UUID.randomUUID();
        NotificationOutbox notification = mock(NotificationOutbox.class);
        when(outboxRepository.findExpiredProcessingIds(
                any(OffsetDateTime.class),
                anyInt()
        )).thenReturn(List.of(notificationId));
        when(outboxRepository.findByIdForUpdate(notificationId))
                .thenReturn(Optional.of(notification));
        when(notification.getStatus()).thenReturn(NotificationStatus.SENT);

        service.recoverExpiredJobs();

        verify(attemptRepository, never())
                .findAttemptsForNotificationUpdate(any(), any());
        verify(metrics).expiredLeases(1);
        verify(metrics, never()).recoveredLease();
        verify(metrics, never()).recoveryError();
        verify(metrics).recoveryFinished(any(Duration.class));
    }

    @Test
    void recordsRecoveryDurationWhenRepositoryLookupFails() {
        doThrow(new IllegalStateException("Database unavailable"))
                .when(outboxRepository)
                .findExpiredProcessingIds(
                        any(OffsetDateTime.class),
                        anyInt()
                );

        assertThrows(
                IllegalStateException.class,
                service::recoverExpiredJobs
        );

        verify(metrics).recoveryFinished(any(Duration.class));
    }

    private void arrangeExpiredJob(
            UUID notificationId,
            NotificationOutbox notification,
            List<NotificationDeliveryAttempt> attempts
    ) {
        when(outboxRepository.findExpiredProcessingIds(
                any(OffsetDateTime.class),
                anyInt()
        )).thenReturn(List.of(notificationId));
        when(outboxRepository.findByIdForUpdate(notificationId))
                .thenReturn(Optional.of(notification));
        when(notification.getStatus())
                .thenReturn(NotificationStatus.PROCESSING);
        when(notification.getLockedAt())
                .thenReturn(OffsetDateTime.now().minusHours(1));
        when(attemptRepository.findAttemptsForNotificationUpdate(
                eq(notificationId),
                any()
        )).thenReturn(attempts);
    }

    private NotificationOutbox expiredNotification(
            int totalAttempts,
            int maxAttempts
    ) {
        NotificationOutbox notification = mock(NotificationOutbox.class);
        when(notification.getStatus()).thenReturn(NotificationStatus.PROCESSING);
        when(notification.getLockedAt())
                .thenReturn(OffsetDateTime.now().minusHours(1));
        when(notification.getTotalAttempts()).thenReturn(totalAttempts);
        when(notification.getMaxAttempts()).thenReturn(maxAttempts);
        return notification;
    }
}
