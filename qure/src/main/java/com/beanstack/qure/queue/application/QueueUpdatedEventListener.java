package com.beanstack.qure.queue.application;

import com.beanstack.qure.queue.application.QueueSseConnectionManager;
import com.beanstack.qure.queue.application.event.QueueUpdatedEvent;
import com.beanstack.qure.queue.infrastructure.redis.QueueRedisMessage;
import com.beanstack.qure.queue.infrastructure.redis.QueueRedisPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class QueueUpdatedEventListener {

    private final QueueRedisPublisher redisPublisher;
    private final QueueSseConnectionManager connectionManager;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleQueueUpdated(QueueUpdatedEvent event) {

        QueueRedisMessage message = new QueueRedisMessage(
                event.dailyQueueId(),
                event.occurredAt()
        );

        try {

            redisPublisher.publish(message);

            log.debug(
                    "Published queue update to Redis. Queue={}",
                    event.dailyQueueId()
            );

        } catch (Exception exception) {

            log.error(
                    "Redis publication failed for queue {}. "
                            + "Falling back to local SSE delivery.",
                    event.dailyQueueId(),
                    exception
            );

            // Preserve real-time updates for patients connected
            // to this instance when Redis is unavailable.
            connectionManager.publishQueueUpdate(
                    event.dailyQueueId(),
                    event.occurredAt()
            );
        }
    }
}
