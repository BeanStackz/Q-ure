
package com.beanstack.qure.notification.domain;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Entity
@Table(name = "notification_delivery_attempts")
public class NotificationDeliveryAttempt {

    @Id
    private UUID id;

    @Column(name = "notification_id", nullable = false)
    private UUID notificationId;

    @Column(name = "attempt_number", nullable = false)
    private int attemptNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryAttemptStatus status;

    @Column(name = "provider_message_id")
    private String providerMessageId;

    @Column(name = "error_code", length = 100)
    private String errorCode;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "started_at", nullable = false)
    private OffsetDateTime startedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    protected NotificationDeliveryAttempt() {
    }

    public static NotificationDeliveryAttempt start(
            UUID notificationId,
            int attemptNumber,
            OffsetDateTime now
    ) {
        NotificationDeliveryAttempt attempt =
                new NotificationDeliveryAttempt();

        attempt.id = UUID.randomUUID();
        attempt.notificationId = notificationId;
        attempt.attemptNumber = attemptNumber;
        attempt.status = DeliveryAttemptStatus.PROCESSING;
        attempt.startedAt = now;

        return attempt;
    }

    public void markAsSent(
            String providerMessageId,
            OffsetDateTime now
    ) {
        this.status = DeliveryAttemptStatus.SENT;
        this.providerMessageId = providerMessageId;
        this.completedAt = now;
    }

    public void markAsFailed(
            String errorCode,
            String errorMessage,
            OffsetDateTime now
    ) {
        this.status = DeliveryAttemptStatus.FAILED;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.completedAt = now;
    }
}
