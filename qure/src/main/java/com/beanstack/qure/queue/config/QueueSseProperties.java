package com.beanstack.qure.queue.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.queue.sse")
public record QueueSseProperties(
        long timeoutMillis,
        long heartbeatIntervalMillis,
        int maxConnectionsPerQueue,
        int maxTotalConnections
) {
    public QueueSseProperties {
        if (timeoutMillis <= 0
                || heartbeatIntervalMillis <= 0
                || maxConnectionsPerQueue <= 0
                || maxTotalConnections <= 0) {
            throw new IllegalArgumentException(
                    "SSE configuration values must be positive"
            );
        }
    }
}
