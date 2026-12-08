package com.beanstack.qure.notification.infrastructure;

import com.beanstack.qure.notification.domain.NotificationDeliveryAttempt;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface NotificationDeliveryAttemptRepository
        extends JpaRepository<NotificationDeliveryAttempt, UUID> {

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
        SELECT a
        FROM NotificationDeliveryAttempt a
        WHERE a.notificationId = :notificationId
        ORDER BY a.attemptNumber DESC
        """)
        List<NotificationDeliveryAttempt> findAttemptsForNotificationUpdate(
                @Param("notificationId") UUID notificationId,
                Pageable pageable
        );

        List<NotificationDeliveryAttempt>
        findAllByNotificationIdOrderByAttemptNumberDesc(
                UUID notificationId
        );
}