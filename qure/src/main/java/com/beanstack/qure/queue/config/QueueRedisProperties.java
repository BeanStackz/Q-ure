package com.beanstack.qure.queue.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.queue.redis")
public record QueueRedisProperties(String channel) {

    public QueueRedisProperties {
        if (channel == null || channel.isBlank()) {
            throw new IllegalArgumentException(
                    "Redis queue channel must not be empty"
            );
        }
    }
}
