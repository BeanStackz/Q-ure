package com.beanstack.qure.notification.application;

import com.beanstack.qure.appointment.application.AppointmentReminderValidationService;
import com.beanstack.qure.notification.config.NotificationProperties;
import com.beanstack.qure.notification.service.EmailService;
import com.beanstack.qure.notification.service.EmailTemplateService;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotificationDeliveryWorkerTest {

    private final NotificationDeliveryClaimService claimService =
            mock(NotificationDeliveryClaimService.class);
    private final NotificationDeliveryResultService resultService =
            mock(NotificationDeliveryResultService.class);
    private final AppointmentReminderValidationService reminderValidationService =
            mock(AppointmentReminderValidationService.class);
    private final EmailService emailService = mock(EmailService.class);
    private final EmailTemplateService templateService =
            mock(EmailTemplateService.class);

    @Test
    void cancelsStaleReminderWithoutRenderingOrSendingEmail() {
        UUID notificationId = UUID.randomUUID();
        UUID attemptId = UUID.randomUUID();
        String claimToken = "worker:claim";
        ClaimedEmailNotification notification =
                new ClaimedEmailNotification(
                        notificationId,
                        attemptId,
                        claimToken,
                        1,
                        "patient@example.com",
                        "Upcoming Appointment Reminder",
                        "APPOINTMENT_REMINDER",
                        Map.of()
                );
        when(claimService.claimBatch(anyString(), anyInt()))
                .thenReturn(List.of(notification));
        when(reminderValidationService.isReminderValid(Map.of()))
                .thenReturn(false);

        NotificationDeliveryWorker worker = new NotificationDeliveryWorker(
                claimService,
                resultService,
                reminderValidationService,
                mock(EmailFailureClassifier.class),
                emailService,
                templateService,
                new NotificationProperties(true, 1, 1000, 5, 1),
                Runnable::run
        );

        worker.poll();

        verify(resultService).markAsCancelled(
                notificationId,
                attemptId,
                claimToken,
                "APPOINTMENT_NO_LONGER_VALID",
                "Appointment was cancelled, rescheduled, or no longer exists"
        );
        verifyNoInteractions(emailService, templateService);
        verify(reminderValidationService).isReminderValid(Map.of());
        verify(claimService).claimBatch(anyString(), anyInt());
        verify(resultService, never()).markAsSent(
                notificationId,
                attemptId,
                claimToken,
                null
        );
    }
}
