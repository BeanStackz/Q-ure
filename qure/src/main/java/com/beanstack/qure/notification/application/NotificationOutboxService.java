
package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.domain.NotificationChannel;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationOutboxService {

    private static final int MAX_ATTEMPTS = 5;

    private final NotificationOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean enqueueEmail(
            String eventType,
            String idempotencyKey,
            UUID recipientUserId,
            String recipientAddress,
            String templateKey,
            String subject,
            Map<String, Object> payload
    ) {

        return enqueue(
                eventType,
                idempotencyKey,
                recipientUserId,
                recipientAddress,
                NotificationChannel.EMAIL,
                templateKey,
                subject,
                payload
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public int cancelPendingAppointmentReminders(UUID appointmentId) {
        return outboxRepository.cancelPendingAppointmentReminders(
                "appointment:reminder:24h:" + appointmentId,
                "appointment:reminder:2h:" + appointmentId,
                OffsetDateTime.now(ZoneOffset.UTC)
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean enqueue(
            String eventType,
            String idempotencyKey,
            UUID recipientUserId,
            String recipientAddress,
            NotificationChannel channel,
            String templateKey,
            String subject,
            Map<String, Object> payload
    ) {

        validate(
                eventType,
                idempotencyKey,
                recipientAddress,
                channel,
                templateKey,
                payload
        );

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        String serializedPayload;

        try {
            serializedPayload = objectMapper.writeValueAsString(payload);
        } catch (JacksonException exception) {
            throw new IllegalArgumentException(
                    "Unable to serialize notification payload",
                    exception
            );
        }

        int inserted = outboxRepository.insertIfAbsent(
                UUID.randomUUID(),
                eventType,
                idempotencyKey,
                recipientUserId,
                recipientAddress,
                channel.name(),
                templateKey,
                subject,
                serializedPayload,
                MAX_ATTEMPTS,
                now
        );

        return inserted == 1;
    }

    private void validate(
            String eventType,
            String idempotencyKey,
            String recipientAddress,
            NotificationChannel channel,
            String templateKey,
            Map<String, Object> payload
    ) {

        if (!StringUtils.hasText(eventType)
                || !StringUtils.hasText(idempotencyKey)
                || !StringUtils.hasText(recipientAddress)
                || channel == null
                || !StringUtils.hasText(templateKey)
                || payload == null) {

            throw new IllegalArgumentException(
                    "Invalid notification details"
            );
        }

        if (idempotencyKey.length() > 200) {
            throw new IllegalArgumentException(
                    "Idempotency key cannot exceed 200 characters"
            );
        }
    }
}
