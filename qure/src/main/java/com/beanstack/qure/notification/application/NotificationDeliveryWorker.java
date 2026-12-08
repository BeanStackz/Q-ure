
package com.beanstack.qure.notification.application;

import com.beanstack.qure.appointment.application.AppointmentReminderValidationService;
import com.beanstack.qure.notification.config.NotificationProperties;
import com.beanstack.qure.notification.provider.EmailMessage;
import com.beanstack.qure.notification.service.EmailService;
import com.beanstack.qure.notification.service.EmailTemplateService;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;

@Slf4j
@Component
@ConditionalOnProperty(
        name = "app.notification.worker.enabled",
        havingValue = "true",
        matchIfMissing = false
)
public class NotificationDeliveryWorker {

    private final NotificationDeliveryClaimService claimService;
    private final NotificationDeliveryResultService resultService;
    private final AppointmentReminderValidationService reminderValidationService;
    private final EmailFailureClassifier failureClassifier;
    private final EmailService emailService;
    private final EmailTemplateService templateService;
    private final NotificationProperties properties;
    private final Executor notificationExecutor;
    private final NotificationMetrics metrics;

    private final Semaphore availableSlots;
    private final String workerId = UUID.randomUUID().toString();

    public NotificationDeliveryWorker(
            NotificationDeliveryClaimService claimService,
            NotificationDeliveryResultService resultService,
            AppointmentReminderValidationService reminderValidationService,
            EmailFailureClassifier failureClassifier,
            EmailService emailService,
            EmailTemplateService templateService,
            NotificationProperties properties,
            @Qualifier("notificationExecutor") Executor notificationExecutor,
            NotificationMetrics metrics
    ) {
        this.claimService = claimService;
        this.resultService = resultService;
        this.reminderValidationService = reminderValidationService;
        this.failureClassifier = failureClassifier;
        this.emailService = emailService;
        this.templateService = templateService;
        this.properties = properties;
        this.notificationExecutor = notificationExecutor;
        this.metrics = metrics;

        this.availableSlots = new Semaphore(
                properties.maxConcurrentJobs()
        );
    }

    @Scheduled(
            fixedDelayString =
                    "${app.notification.worker.poll-interval-ms:5000}"
    )
    public void poll() {

        int acquiredSlots = 0;

        while (acquiredSlots < properties.maxConcurrentJobs()
                && availableSlots.tryAcquire()) {

            acquiredSlots++;
        }

        if (acquiredSlots == 0) {
            return;
        }

        List<ClaimedEmailNotification> notifications;

        try {
            notifications = claimService.claimBatch(
                    workerId,
                    Math.min(acquiredSlots, properties.batchSize())
            );
        } catch (Exception exception) {

            availableSlots.release(acquiredSlots);
            metrics.claimError();


            log.error("Unable to claim notification jobs", exception);

            return;
        }

        int unusedSlots = acquiredSlots - notifications.size();

        if (unusedSlots > 0) {
            availableSlots.release(unusedSlots);
        }

        for (ClaimedEmailNotification notification : notifications) {

            try {
                notificationExecutor.execute(
                        () -> deliver(notification)
                );
            } catch (RejectedExecutionException exception) {

                availableSlots.release();

                metrics.rejectedJob();

                log.error(
                        "Notification worker rejected job {}",
                        notification.notificationId(),
                        exception
                );

                // The job remains PROCESSING.
                // Lease recovery will handle abandoned jobs.
            }
        }
    }

    private void deliver(ClaimedEmailNotification notification) {

        long startedAt = System.nanoTime();
        metrics.deliveryStarted();

        try {
            if ("APPOINTMENT_REMINDER".equals(notification.templateKey())) {
                boolean valid = reminderValidationService.isReminderValid(
                        notification.payload()
                );

                if (!valid) {
                    resultService.markAsCancelled(
                            notification.notificationId(),
                            notification.attemptId(),
                            notification.claimToken(),
                            "APPOINTMENT_NO_LONGER_VALID",
                            "Appointment was cancelled, rescheduled, or no longer exists"
                    );

                    metrics.deliveryCancelled();

                    log.info(
                            "Skipped stale appointment reminder. Notification ID={}",
                            notification.notificationId()
                    );

                    return;
                }
            }

            EmailMessage message;
            try {
                message = templateService.renderEmail(
                        notification.templateKey(),
                        notification.payload(),
                        notification.recipient(),
                        notification.subject()
                );
            } catch (Exception templateException) {
                resultService.handleFailure(
                        notification.notificationId(),
                        notification.attemptId(),
                        notification.claimToken(),
                        "INVALID_EMAIL_TEMPLATE",
                        safeErrorMessage(templateException),
                        false
                );
                metrics.deliveryFailed(false);

                return;
            }

            String providerMessageId;
            try {
                providerMessageId = emailService.sendEmail(message);
            } catch (Exception providerException) {
                boolean retryable =
                        failureClassifier.isRetryable(providerException);

                resultService.handleFailure(
                        notification.notificationId(),
                        notification.attemptId(),
                        notification.claimToken(),
                        failureClassifier.errorCode(providerException),
                        safeErrorMessage(providerException),
                        retryable
                );
                metrics.deliveryFailed(retryable);

                return;
            }

            try {
                resultService.markAsSent(
                        notification.notificationId(),
                        notification.attemptId(),
                        notification.claimToken(),
                        providerMessageId
                );
                metrics.deliverySent();
            } catch (Exception persistenceException) {
                metrics.persistenceError();

                log.error(
                        "Provider accepted email but result persistence failed. ID={}",
                        notification.notificationId(),
                        persistenceException
                );
            }

        } catch (Exception exception) {
            metrics.unexpectedError();

            log.error(
                    "Unexpected notification worker failure. ID={}",
                    notification.notificationId(),
                    exception
            );

        } finally {
            try {
                metrics.deliveryFinished(
                        Duration.ofNanos(System.nanoTime() - startedAt)
                );
            } finally {
                availableSlots.release();
            }
        }
    }

    private String safeErrorMessage(Exception exception) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return exception.getClass().getSimpleName();
        }

        return message.length() > 2000
                ? message.substring(0, 2000)
                : message;
    }
}
