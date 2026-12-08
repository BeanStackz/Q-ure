
package com.beanstack.qure.notification.domain;

import jakarta.persistence.*;
import lombok.Getter;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Getter
@Entity
@Table(name = "notification_outbox")
public class NotificationOutbox {

    @Id
    private UUID id;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String idempotencyKey;

    @Column(name = "recipient_user_id")
    private UUID recipientUserId;

    @Column(name = "recipient_address", nullable = false, length = 320)
    private String recipientAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationChannel channel;

    @Column(name = "template_key", nullable = false, length = 100)
    private String templateKey;

    @Column(length = 255)
    private String subject;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationStatus status;

    @Column(name = "total_attempts", nullable = false)
    private int totalAttempts;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts;

    @Column(name = "scheduled_at", nullable = false)
    private OffsetDateTime scheduledAt;

    @Column(name = "next_attempt_at", nullable = false)
    private OffsetDateTime nextAttemptAt;

    @Column(name = "locked_at")
    private OffsetDateTime lockedAt;

    @Column(name = "locked_by", length = 100)
    private String lockedBy;

    @Column(name = "provider_message_id")
    private String providerMessageId;

    @Column(name = "sent_at")
    private OffsetDateTime sentAt;

    @Column(name = "last_error_code", length = 100)
    private String lastErrorCode;

    @Column(name = "last_error_message")
    private String lastErrorMessage;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected NotificationOutbox() {
    }

    public void markAsProcessing(
            String claimToken,
            OffsetDateTime now
    ) {
        this.status = NotificationStatus.PROCESSING;
        this.lockedBy = claimToken;
        this.lockedAt = now;
        this.updatedAt = now;
    }

    public void markAsSent(
            String providerMessageId,
            OffsetDateTime now
    ) {
        this.status = NotificationStatus.SENT;
        this.providerMessageId = providerMessageId;
        this.sentAt = now;
        this.lockedAt = null;
        this.lockedBy = null;
        this.lastErrorCode = null;
        this.lastErrorMessage = null;
        this.updatedAt = now;
    }

    public void recordAttempt() {
        if (totalAttempts >= maxAttempts) {
            throw new IllegalStateException(
                    "Maximum notification attempts reached"
            );
        }

        this.totalAttempts++;
    }

    public void scheduleRetry(
            OffsetDateTime nextAttemptAt,
            String errorCode,
            String errorMessage,
            OffsetDateTime now
    ) {
        this.status = NotificationStatus.RETRY_SCHEDULED;
        this.nextAttemptAt = nextAttemptAt;
        this.lastErrorCode = errorCode;
        this.lastErrorMessage = errorMessage;
        this.lockedAt = null;
        this.lockedBy = null;
        this.updatedAt = now;
    }

    public void markAsFailed(
            String errorCode,
            String errorMessage,
            OffsetDateTime now
    ) {
        this.status = NotificationStatus.FAILED;
        this.lastErrorCode = errorCode;
        this.lastErrorMessage = errorMessage;
        this.lockedAt = null;
        this.lockedBy = null;
        this.updatedAt = now;
    }

    public void markAsCancelled(
            String errorCode,
            String errorMessage,
            OffsetDateTime now
    ) {
        this.status = NotificationStatus.CANCELLED;
        this.lastErrorCode = errorCode;
        this.lastErrorMessage = errorMessage;
        this.lockedAt = null;
        this.lockedBy = null;
        this.updatedAt = now;
    }

    public boolean isOwnedBy(String claimToken) {
        return status == NotificationStatus.PROCESSING
                && claimToken.equals(lockedBy);
    }

    public void manuallyRetry(OffsetDateTime now) {

        if (this.status != NotificationStatus.FAILED) {
            throw new IllegalStateException(
                    "Only failed notifications can be manually retried"
            );
        }

        // If automatic attempts were exhausted, grant one additional attempt.
        if (this.totalAttempts >= this.maxAttempts) {
            this.maxAttempts = this.totalAttempts + 1;
        }

        this.status = NotificationStatus.PENDING;
        this.nextAttemptAt = now;

        this.lockedAt = null;
        this.lockedBy = null;

        this.updatedAt = now;
    }

    
}
