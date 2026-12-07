
package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.domain.NotificationDeliveryAttempt;
import com.beanstack.qure.notification.domain.NotificationOutbox;
import com.beanstack.qure.notification.infrastructure.NotificationDeliveryAttemptRepository;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationDeliveryClaimService {

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationDeliveryAttemptRepository attemptRepository;

    @Transactional
    public List<ClaimedEmailNotification> claimBatch(
            String workerId,
            int batchSize
    ) {

        OffsetDateTime now = OffsetDateTime.now();

        List<UUID> notificationIds =
                outboxRepository.findReadyNotificationIds(
                        now,
                        batchSize
                );

        List<NotificationOutbox> notifications =
                outboxRepository.findAllById(notificationIds);

        List<ClaimedEmailNotification> claimed =
                new ArrayList<>();

        for (NotificationOutbox notification : notifications) {

            String claimToken = workerId + ":" + UUID.randomUUID();

			notification.markAsProcessing(claimToken, now);
			notification.recordAttempt();

            int attemptNumber = notification.getTotalAttempts();

            NotificationDeliveryAttempt attempt =
                    NotificationDeliveryAttempt.start(
                            notification.getId(),
                            attemptNumber,
                            now
                    );
            

            attemptRepository.save(attempt);

            claimed.add(new ClaimedEmailNotification(
                    notification.getId(),
                    attempt.getId(),
                    claimToken,
                    attemptNumber,
                    notification.getRecipientAddress(),
                    notification.getSubject(),
                    notification.getTemplateKey(),
                    notification.getPayload()
            ));
        }

        return claimed;
    }
}
