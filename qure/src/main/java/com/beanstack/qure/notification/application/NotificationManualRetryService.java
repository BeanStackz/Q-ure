package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.domain.NotificationOutbox;
import com.beanstack.qure.notification.exception.NotificationNotFoundException;
import com.beanstack.qure.notification.exception.NotificationRetryNotAllowedException;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationManualRetryService {

    private final NotificationOutboxRepository outboxRepository;

    @Transactional
    public void retry(UUID notificationId) {

        NotificationOutbox notification = outboxRepository
                .findByIdForUpdate(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(
                        notificationId
                ));

        try {
            notification.manuallyRetry(OffsetDateTime.now());
        } catch (IllegalStateException exception) {
            throw new NotificationRetryNotAllowedException(
                    notificationId,
                    notification.getStatus().name()
            );
        }
    }
}