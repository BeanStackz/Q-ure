
package com.beanstack.qure.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.notification.worker")
public record NotificationProperties(
        boolean enabled,
        int batchSize,
        long pollIntervalMs,
        long leaseTimeoutMinutes,
        int maxConcurrentJobs
) {
    public NotificationProperties {
        if (batchSize <= 0
                || pollIntervalMs <= 0
                || leaseTimeoutMinutes <= 0
                || maxConcurrentJobs <= 0) {
            throw new IllegalArgumentException(
                    "Notification worker configuration must be positive"
            );
        }
    }
}
