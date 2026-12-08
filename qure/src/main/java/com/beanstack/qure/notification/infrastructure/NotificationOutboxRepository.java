
package com.beanstack.qure.notification.infrastructure;

import com.beanstack.qure.notification.domain.NotificationOutbox;
import com.beanstack.qure.notification.domain.NotificationStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationOutboxRepository
        extends JpaRepository<NotificationOutbox, UUID>,
        JpaSpecificationExecutor<NotificationOutbox> {

    Optional<NotificationOutbox> findByIdempotencyKey(
            String idempotencyKey
    );

    long countByRecipientUserId(UUID recipientUserId);

    @Modifying
    @Query(value = """
        UPDATE notification_outbox
        SET status = 'CANCELLED',
            locked_at = NULL,
            locked_by = NULL,
            last_error_code = 'APPOINTMENT_CANCELLED',
            last_error_message =
                'Appointment was cancelled or rescheduled before reminder delivery',
            updated_at = :now
        WHERE event_type = 'APPOINTMENT_REMINDER'
          AND idempotency_key IN (:reminder24Key, :reminder2Key)
          AND status IN ('PENDING', 'RETRY_SCHEDULED')
        """, nativeQuery = true)
    int cancelPendingAppointmentReminders(
            @Param("reminder24Key") String reminder24Key,
            @Param("reminder2Key") String reminder2Key,
            @Param("now") OffsetDateTime now
    );

    @Modifying
    @Query(value = """
        INSERT INTO notification_outbox (
            id,
            event_type,
            idempotency_key,
            recipient_user_id,
            recipient_address,
            channel,
            template_key,
            subject,
            payload,
            status,
            total_attempts,
            max_attempts,
            scheduled_at,
            next_attempt_at,
            created_at,
            updated_at
        )
        VALUES (
            :id,
            :eventType,
            :idempotencyKey,
            :recipientUserId,
            :recipientAddress,
            :channel,
            :templateKey,
            :subject,
            CAST(:payload AS jsonb),
            'PENDING',
            0,
            :maxAttempts,
            :scheduledAt,
            :scheduledAt,
            :scheduledAt,
            :scheduledAt
        )
        ON CONFLICT (idempotency_key) DO NOTHING
        """, nativeQuery = true)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("eventType") String eventType,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("recipientUserId") UUID recipientUserId,
            @Param("recipientAddress") String recipientAddress,
            @Param("channel") String channel,
            @Param("templateKey") String templateKey,
            @Param("subject") String subject,
            @Param("payload") String payload,
            @Param("maxAttempts") int maxAttempts,
            @Param("scheduledAt") OffsetDateTime scheduledAt
    );


    @Query(value = """
        SELECT id
        FROM notification_outbox
        WHERE status IN ('PENDING', 'RETRY_SCHEDULED')
        AND next_attempt_at <= :now
        ORDER BY next_attempt_at ASC, created_at ASC
        LIMIT :batchSize
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<UUID> findReadyNotificationIds(
            @Param("now") OffsetDateTime now,
            @Param("batchSize") int batchSize
    );


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT n
        FROM NotificationOutbox n
        WHERE n.id = :id
        """)
    Optional<NotificationOutbox> findByIdForUpdate(
            @Param("id") UUID id
    );

    @Query(value = """
        SELECT id
        FROM notification_outbox
        WHERE status = 'PROCESSING'
        AND locked_at <= :cutoff
        ORDER BY locked_at ASC
        LIMIT :batchSize
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<UUID> findExpiredProcessingIds(
            @Param("cutoff") OffsetDateTime cutoff,
            @Param("batchSize") int batchSize
    );

    long countByStatus(NotificationStatus status);

    long countByStatusAndLockedAtBefore(
            NotificationStatus status,
            OffsetDateTime cutoff
    );

    @Query(value = """
        SELECT COUNT(*)
        FROM notification_outbox
        WHERE status = 'FAILED'
        AND total_attempts >= max_attempts
        """, nativeQuery = true)
    long countExhaustedFailedNotifications();

}
