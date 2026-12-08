package com.beanstack.qure.notification.application;

import com.beanstack.qure.appointment.application.AppointmentReminderValidationService;
import com.beanstack.qure.notification.config.NotificationProperties;
import com.beanstack.qure.notification.provider.EmailMessage;
import com.beanstack.qure.notification.service.EmailService;
import com.beanstack.qure.notification.service.EmailTemplateService;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
    private final EmailFailureClassifier failureClassifier =
            mock(EmailFailureClassifier.class);
    private final EmailService emailService = mock(EmailService.class);
    private final EmailTemplateService templateService =
            mock(EmailTemplateService.class);
    private final NotificationMetrics metrics =
            mock(NotificationMetrics.class);

    @Test
    void cancelsStaleReminderWithoutRenderingOrSendingEmail() {
        ClaimedEmailNotification notification =
                notification("APPOINTMENT_REMINDER");
        when(claimService.claimBatch(anyString(), anyInt()))
                .thenReturn(List.of(notification));
        when(reminderValidationService.isReminderValid(Map.of()))
                .thenReturn(false);

        worker().poll();

        verify(resultService).markAsCancelled(
                notification.notificationId(),
                notification.attemptId(),
                notification.claimToken(),
                "APPOINTMENT_NO_LONGER_VALID",
                "Appointment was cancelled, rescheduled, or no longer exists"
        );
        verifyNoInteractions(emailService, templateService);
        verify(metrics).deliveryStarted();
        verify(metrics).deliveryCancelled();
        verify(metrics).deliveryFinished(any(Duration.class));
    }

    @Test
    void recordsNonRetryableTemplateFailure() throws Exception {
        ClaimedEmailNotification notification = notification("BOOKING");
        IllegalArgumentException templateFailure =
                new IllegalArgumentException("Invalid template");
        when(claimService.claimBatch(anyString(), anyInt()))
                .thenReturn(List.of(notification));
        when(templateService.renderEmail(
                notification.templateKey(),
                notification.payload(),
                notification.recipient(),
                notification.subject()
        )).thenThrow(templateFailure);

        worker().poll();

        verify(resultService).handleFailure(
                notification.notificationId(),
                notification.attemptId(),
                notification.claimToken(),
                "INVALID_EMAIL_TEMPLATE",
                "Invalid template",
                false
        );
        verify(metrics).deliveryFailed(false);
        verify(metrics).deliveryFinished(any(Duration.class));
        verifyNoInteractions(reminderValidationService, emailService);
    }

    @Test
    void recordsRetryableProviderFailure() throws Exception {
        ClaimedEmailNotification notification = notification("BOOKING");
        EmailMessage message = new EmailMessage(
                notification.recipient(),
                notification.subject(),
                "<p>Body</p>",
                "Body"
        );
        IllegalStateException providerFailure =
                new IllegalStateException("Temporary provider issue");
        when(claimService.claimBatch(anyString(), anyInt()))
                .thenReturn(List.of(notification));
        when(templateService.renderEmail(
                notification.templateKey(),
                notification.payload(),
                notification.recipient(),
                notification.subject()
        )).thenReturn(message);
        when(emailService.sendEmail(message)).thenThrow(providerFailure);
        when(failureClassifier.isRetryable(providerFailure)).thenReturn(true);
        when(failureClassifier.errorCode(providerFailure))
                .thenReturn("TEMPORARY_PROVIDER_ERROR");

        worker().poll();

        verify(resultService).handleFailure(
                notification.notificationId(),
                notification.attemptId(),
                notification.claimToken(),
                "TEMPORARY_PROVIDER_ERROR",
                "Temporary provider issue",
                true
        );
        verify(metrics).deliveryFailed(true);
        verify(metrics).deliveryFinished(any(Duration.class));
        verify(resultService, never()).markAsSent(
                eq(notification.notificationId()),
                eq(notification.attemptId()),
                eq(notification.claimToken()),
                any()
        );
    }

    @Test
    void recordsSuccessfulDelivery() throws Exception {
        ClaimedEmailNotification notification = notification("BOOKING");
        EmailMessage message = new EmailMessage(
                notification.recipient(),
                notification.subject(),
                "<p>Body</p>",
                "Body"
        );
        when(claimService.claimBatch(anyString(), anyInt()))
                .thenReturn(List.of(notification));
        when(templateService.renderEmail(
                notification.templateKey(),
                notification.payload(),
                notification.recipient(),
                notification.subject()
        )).thenReturn(message);
        when(emailService.sendEmail(message)).thenReturn("provider-id");

        worker().poll();

        verify(resultService).markAsSent(
                notification.notificationId(),
                notification.attemptId(),
                notification.claimToken(),
                "provider-id"
        );
        verify(metrics).deliverySent();
        verify(metrics).deliveryFinished(any(Duration.class));
    }

    @Test
    void recordsPersistenceErrorWhenProviderAcceptedEmail() throws Exception {
        ClaimedEmailNotification notification = notification("BOOKING");
        EmailMessage message = new EmailMessage(
                notification.recipient(),
                notification.subject(),
                "<p>Body</p>",
                "Body"
        );
        when(claimService.claimBatch(anyString(), anyInt()))
                .thenReturn(List.of(notification));
        when(templateService.renderEmail(
                notification.templateKey(),
                notification.payload(),
                notification.recipient(),
                notification.subject()
        )).thenReturn(message);
        when(emailService.sendEmail(message)).thenReturn("provider-id");
        doThrow(new IllegalStateException("Database unavailable"))
                .when(resultService)
                .markAsSent(
                        notification.notificationId(),
                        notification.attemptId(),
                        notification.claimToken(),
                        "provider-id"
                );

        worker().poll();

        verify(metrics).persistenceError();
        verify(metrics, never()).deliverySent();
        verify(metrics).deliveryFinished(any(Duration.class));
    }

    private NotificationDeliveryWorker worker() {
        return new NotificationDeliveryWorker(
                claimService,
                resultService,
                reminderValidationService,
                failureClassifier,
                emailService,
                templateService,
                new NotificationProperties(true, 1, 1000, 5, 1),
                Runnable::run,
                metrics
        );
    }

    private ClaimedEmailNotification notification(String templateKey) {
        return new ClaimedEmailNotification(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "worker:claim",
                1,
                "patient@example.com",
                "Test notification",
                templateKey,
                Map.of()
        );
    }
}
