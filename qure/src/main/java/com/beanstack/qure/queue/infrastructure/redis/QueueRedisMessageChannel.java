
package com.beanstack.qure.queue.infrastructure.redis;

import com.beanstack.qure.queue.config.QueueRedisProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QueueRedisMessageChannel {

    private final QueueRedisProperties properties;

    public String channel() {
        return properties.channel();
    }
}
