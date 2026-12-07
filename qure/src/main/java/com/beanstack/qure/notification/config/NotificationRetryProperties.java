
package com.beanstack.qure.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.notification.retry")
public record NotificationRetryProperties(
        long baseDelaySeconds,
        long maxDelaySeconds,
        int jitterPercentage
) {
    public NotificationRetryProperties {
        if (baseDelaySeconds <= 0
                || maxDelaySeconds < baseDelaySeconds
                || jitterPercentage < 0
                || jitterPercentage > 100) {
            throw new IllegalArgumentException(
                    "Invalid notification retry configuration"
            );
        }
    }
}
