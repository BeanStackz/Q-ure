package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.domain.NotificationDeliveryAttempt;
import com.beanstack.qure.notification.domain.NotificationOutbox;
import com.beanstack.qure.notification.infrastructure.NotificationDeliveryAttemptRepository;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationDeliveryResultServiceTest {

    private final NotificationOutboxRepository outboxRepository =
            mock(NotificationOutboxRepository.class);
    private final NotificationDeliveryAttemptRepository attemptRepository =
            mock(NotificationDeliveryAttemptRepository.class);
    private final NotificationDeliveryResultService service =
            new NotificationDeliveryResultService(
                    outboxRepository,
                    attemptRepository,
                    mock(NotificationRetryPolicy.class)
            );

    @Test
    void marksStaleReminderAttemptFailedAndOutboxCancelled() {
        UUID notificationId = UUID.randomUUID();
        UUID attemptId = UUID.randomUUID();
        String claimToken = "worker:claim";
        String errorCode = "APPOINTMENT_NO_LONGER_VALID";
        String errorMessage =
                "Appointment was cancelled, rescheduled, or no longer exists";
        NotificationOutbox notification = mock(NotificationOutbox.class);
        NotificationDeliveryAttempt attempt =
                mock(NotificationDeliveryAttempt.class);

        when(outboxRepository.findByIdForUpdate(notificationId))
                .thenReturn(Optional.of(notification));
        when(notification.isOwnedBy(claimToken)).thenReturn(true);
        when(attemptRepository.findById(attemptId))
                .thenReturn(Optional.of(attempt));

        service.markAsCancelled(
                notificationId,
                attemptId,
                claimToken,
                errorCode,
                errorMessage
        );

        verify(attempt).markAsFailed(
                eq(errorCode),
                eq(errorMessage),
                any()
        );
        verify(notification).markAsCancelled(
                eq(errorCode),
                eq(errorMessage),
                any()
        );
    }
}
