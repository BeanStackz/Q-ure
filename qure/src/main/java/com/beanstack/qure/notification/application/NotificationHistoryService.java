package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.api.dto.NotificationAttemptResponse;
import com.beanstack.qure.notification.api.dto.NotificationDetailResponse;
import com.beanstack.qure.notification.api.dto.NotificationSummaryResponse;

import com.beanstack.qure.notification.domain.NotificationDeliveryAttempt;
import com.beanstack.qure.notification.domain.NotificationOutbox;
import com.beanstack.qure.notification.domain.NotificationStatus;
import com.beanstack.qure.notification.exception.NotificationNotFoundException;
import com.beanstack.qure.notification.infrastructure.NotificationDeliveryAttemptRepository;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationHistoryService {

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationDeliveryAttemptRepository attemptRepository;

    public Page<NotificationSummaryResponse> search(
            NotificationStatus status,
            String eventType,
            String recipient,
            OffsetDateTime fromDate,
            OffsetDateTime toDate,
            Pageable pageable
    ) {

        validateDateRange(fromDate, toDate);

        String normalizedEventType = normalize(eventType);
        String normalizedRecipient = normalize(recipient);

        Specification<NotificationOutbox> specification =
                (root, query, criteriaBuilder) -> {
                    List<Predicate> predicates = new ArrayList<>();

                    if (status != null) {
                        predicates.add(criteriaBuilder.equal(
                                root.get("status"),
                                status
                        ));
                    }

                    if (normalizedEventType != null) {
                        predicates.add(criteriaBuilder.equal(
                                root.get("eventType"),
                                normalizedEventType
                        ));
                    }

                    if (normalizedRecipient != null) {
                        String recipientPattern = "%"
                                + normalizedRecipient.toLowerCase(Locale.ROOT)
                                + "%";
                        predicates.add(criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("recipientAddress")
                                ),
                                recipientPattern
                        ));
                    }

                    if (fromDate != null) {
                        predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                                root.get("createdAt"),
                                fromDate
                        ));
                    }

                    if (toDate != null) {
                        predicates.add(criteriaBuilder.lessThanOrEqualTo(
                                root.get("createdAt"),
                                toDate
                        ));
                    }

                    return criteriaBuilder.and(
                            predicates.toArray(Predicate[]::new)
                    );
                };

        Page<NotificationOutbox> notifications =
                outboxRepository.findAll(specification, pageable);

        return notifications.map(this::toSummaryResponse);
    }

    public NotificationDetailResponse getDetails(UUID notificationId) {

        NotificationOutbox notification = outboxRepository
                .findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(
                        notificationId
                ));

        return toDetailResponse(notification);
    }

    public List<NotificationAttemptResponse> getAttempts(
            UUID notificationId
    ) {

        if (!outboxRepository.existsById(notificationId)) {
            throw new NotificationNotFoundException(notificationId);
        }

        return attemptRepository
                .findAllByNotificationIdOrderByAttemptNumberDesc(
                        notificationId
                )
                .stream()
                .map(this::toAttemptResponse)
                .toList();
    }

    private NotificationSummaryResponse toSummaryResponse(
            NotificationOutbox notification
    ) {

        return new NotificationSummaryResponse(
                notification.getId(),
                notification.getEventType(),
                notification.getRecipientAddress(),
                notification.getChannel().name(),
                notification.getTemplateKey(),
                notification.getSubject(),
                notification.getStatus(),
                notification.getTotalAttempts(),
                notification.getMaxAttempts(),
                notification.getScheduledAt(),
                notification.getNextAttemptAt(),
                notification.getSentAt(),
                notification.getLastErrorCode(),
                notification.getCreatedAt(),
                notification.getUpdatedAt()
        );
    }

    private NotificationDetailResponse toDetailResponse(
            NotificationOutbox notification
    ) {

        return new NotificationDetailResponse(
                notification.getId(),
                notification.getRecipientUserId(),
                notification.getEventType(),
                notification.getIdempotencyKey(),
                notification.getRecipientAddress(),
                notification.getChannel().name(),
                notification.getTemplateKey(),
                notification.getSubject(),
                notification.getStatus(),
                notification.getTotalAttempts(),
                notification.getMaxAttempts(),
                notification.getScheduledAt(),
                notification.getNextAttemptAt(),
                notification.getLockedAt(),
                notification.getLockedBy(),
                notification.getProviderMessageId(),
                notification.getSentAt(),
                notification.getLastErrorCode(),
                notification.getLastErrorMessage(),
                notification.getCreatedAt(),
                notification.getUpdatedAt()
        );
    }

    private NotificationAttemptResponse toAttemptResponse(
            NotificationDeliveryAttempt attempt
    ) {

        return new NotificationAttemptResponse(
                attempt.getId(),
                attempt.getNotificationId(),
                attempt.getAttemptNumber(),
                attempt.getStatus(),
                attempt.getProviderMessageId(),
                attempt.getErrorCode(),
                attempt.getErrorMessage(),
                attempt.getStartedAt(),
                attempt.getCompletedAt()
        );
    }

    private void validateDateRange(
            OffsetDateTime fromDate,
            OffsetDateTime toDate
    ) {

        if (fromDate != null && toDate != null
                && fromDate.isAfter(toDate)) {

            throw new IllegalArgumentException(
                    "'from' date must be before or equal to 'to' date"
            );
        }
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}