package com.beanstack.qure.queue.application.event;

import java.time.OffsetDateTime;
import java.util.UUID;

public record QueueUpdatedEvent(
        UUID dailyQueueId,
        UUID doctorProfileId,
        OffsetDateTime occurredAt
) {
}