package com.beanstack.qure.queue.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.beanstack.qure.queue.config.QueueSseProperties;

class QueueSseConnectionManagerTest {

    @Test
    void rejectsNullQueueIdsAndTimestamps() {
        QueueSseConnectionManager manager = manager(1, 1);

        assertThrows(NullPointerException.class, () -> manager.subscribe(null));
        assertThrows(
                NullPointerException.class,
                () -> manager.publishQueueUpdate(null, OffsetDateTime.now())
        );
        assertThrows(
                NullPointerException.class,
                () -> manager.publishQueueUpdate(UUID.randomUUID(), null)
        );
        assertThrows(
                NullPointerException.class,
                () -> manager.getConnectionCount(null)
        );
    }

    @Test
    void enforcesConnectionLimitsWithoutLeakingCounts() {
        QueueSseConnectionManager manager = manager(1, 2);
        UUID firstQueueId = UUID.randomUUID();
        UUID secondQueueId = UUID.randomUUID();
        UUID rejectedQueueId = UUID.randomUUID();

        manager.subscribe(firstQueueId);
        assertThrows(
                ResponseStatusException.class,
                () -> manager.subscribe(firstQueueId)
        );

        manager.subscribe(secondQueueId);
        assertThrows(
                ResponseStatusException.class,
                () -> manager.subscribe(rejectedQueueId)
        );

        assertEquals(2, manager.getTotalConnectionCount());
        assertEquals(1, manager.getConnectionCount(firstQueueId));
        assertEquals(1, manager.getConnectionCount(secondQueueId));
        assertEquals(0, manager.getConnectionCount(rejectedQueueId));
    }

    private QueueSseConnectionManager manager(
            int maxConnectionsPerQueue,
            int maxTotalConnections
    ) {
        return new QueueSseConnectionManager(new QueueSseProperties(
                1_800_000,
                25_000,
                maxConnectionsPerQueue,
                maxTotalConnections
        ));
    }
}
