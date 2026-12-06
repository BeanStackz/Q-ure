
package com.beanstack.qure.notification.infrastructure;

import com.beanstack.qure.notification.domain.NotificationOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface NotificationOutboxRepository
        extends JpaRepository<NotificationOutbox, UUID> {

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

}
