
package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.config.NotificationRetryProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

@Component
@RequiredArgsConstructor
public class NotificationRetryPolicy {

    private final NotificationRetryProperties properties;

    public Duration calculateDelay(int attemptNumber) {

        long delay = properties.baseDelaySeconds();

        for (int i = 1; i < attemptNumber; i++) {
            if (delay >= properties.maxDelaySeconds() / 2) {
                delay = properties.maxDelaySeconds();
                break;
            }

            delay *= 2;
        }

        delay = Math.min(delay, properties.maxDelaySeconds());

        int jitterPercentage = properties.jitterPercentage();

        if (jitterPercentage == 0) {
            return Duration.ofSeconds(delay);
        }

        long jitterRange =
                delay * jitterPercentage / 100;

        long minimum = Math.max(1, delay - jitterRange);
        long maximum = delay + jitterRange;

        long jitteredDelay = ThreadLocalRandom.current()
                .nextLong(minimum, maximum + 1);

        return Duration.ofSeconds(jitteredDelay);
    }
}
