
package com.beanstack.qure.queue.infrastructure.redis;

import com.beanstack.qure.queue.application.QueueSseConnectionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class QueueRedisSubscriber implements MessageListener {

    private final QueueSseConnectionManager connectionManager;

    @Override
    public void onMessage(Message message, byte[] pattern) {

        try {
            String payload = new String(
                    message.getBody(),
                    StandardCharsets.UTF_8
            );

            QueueRedisMessage redisMessage =
                    QueueRedisMessage.deserialize(payload);

            connectionManager.publishQueueUpdate(
                    redisMessage.dailyQueueId(),
                    redisMessage.occurredAt()
            );

        } catch (Exception exception) {

            log.error(
                    "Failed to process Redis queue update message",
                    exception
            );
        }
    }
}
