
package com.beanstack.qure.queue.infrastructure.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QueueRedisPublisher {

    private final StringRedisTemplate redisTemplate;
    private final QueueRedisMessageChannel messageChannel;

    public void publish(QueueRedisMessage message) {

        redisTemplate.convertAndSend(
                messageChannel.channel(),
                message.serialize()
        );
    }
}
