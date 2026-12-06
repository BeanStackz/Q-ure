package com.beanstack.qure.queue.infrastructure.redis;

import java.time.OffsetDateTime;
import java.util.UUID;

public record QueueRedisMessage(
        UUID dailyQueueId,
        OffsetDateTime occurredAt
) {

    public String serialize() {
        return "v1|" + dailyQueueId + "|" + occurredAt;
    }

    public static QueueRedisMessage deserialize(String payload) {

        String[] parts = payload.split("\\|", 3);

        if (parts.length != 3 || !"v1".equals(parts[0])) {
            throw new IllegalArgumentException(
                    "Invalid queue Redis message"
            );
        }

        return new QueueRedisMessage(
                UUID.fromString(parts[1]),
                OffsetDateTime.parse(parts[2])
        );
    }
}
