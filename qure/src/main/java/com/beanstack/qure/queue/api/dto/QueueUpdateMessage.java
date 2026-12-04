package com.beanstack.qure.queue.api.dto;

import java.time.OffsetDateTime;

public record QueueUpdateMessage(
        String type,
        OffsetDateTime occurredAt
) {
}