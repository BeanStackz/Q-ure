package com.beanstack.qure.notification.application;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class NotificationMetrics {

    private final Counter deliveryStarted;
    private final Counter deliverySent;
    private final Counter deliveryFailed;
    private final Counter deliveryCancelled;
    private final Counter deliveryRetry;

    private final Counter claimErrors;
    private final Counter rejectedJobs;
    private final Counter unexpectedErrors;
    private final Counter persistenceErrors;

    private final Timer deliveryDuration;

    private final AtomicInteger activeDeliveries = new AtomicInteger(0);

    public NotificationMetrics(MeterRegistry registry) {

        this.deliveryStarted = Counter.builder(
                        "qure.notification.delivery.started"
                )
                .description("Total notification delivery attempts started")
                .register(registry);

        this.deliverySent = Counter.builder(
                        "qure.notification.delivery.sent"
                )
                .description("Notifications successfully recorded as sent")
                .register(registry);

        this.deliveryFailed = Counter.builder(
                        "qure.notification.delivery.failed"
                )
                .description("Failed notification delivery attempts")
                .register(registry);

        this.deliveryCancelled = Counter.builder(
                        "qure.notification.delivery.cancelled"
                )
                .description("Stale notifications cancelled before delivery")
                .register(registry);

        this.deliveryRetry = Counter.builder(
                        "qure.notification.delivery.retry"
                )
                .description("Notification failures scheduled for retry")
                .register(registry);

        this.claimErrors = Counter.builder(
                        "qure.notification.worker.claim.errors"
                )
                .description("Notification batch claim failures")
                .register(registry);

        this.rejectedJobs = Counter.builder(
                        "qure.notification.worker.rejected"
                )
                .description("Notification jobs rejected by executor")
                .register(registry);

        this.unexpectedErrors = Counter.builder(
                        "qure.notification.worker.unexpected.errors"
                )
                .description("Unexpected notification worker errors")
                .register(registry);

        this.persistenceErrors = Counter.builder(
                        "qure.notification.delivery.persistence.errors"
                )
                .description("Failed notification result persistence operations")
                .register(registry);

        this.deliveryDuration = Timer.builder(
                        "qure.notification.delivery.duration"
                )
                .description("Notification delivery processing duration")
                .register(registry);

        registry.gauge(
                "qure.notification.worker.active",
                activeDeliveries
        );
    }

    public void deliveryStarted() {
        deliveryStarted.increment();
        activeDeliveries.incrementAndGet();
    }

    public void deliverySent() {
        deliverySent.increment();
    }

    public void deliveryFailed(boolean retryable) {
        deliveryFailed.increment();

        if (retryable) {
            deliveryRetry.increment();
        }
    }

    public void deliveryCancelled() {
        deliveryCancelled.increment();
    }

    public void claimError() {
        claimErrors.increment();
    }

    public void rejectedJob() {
        rejectedJobs.increment();
    }

    public void unexpectedError() {
        unexpectedErrors.increment();
    }

    public void persistenceError() {
        persistenceErrors.increment();
    }

    public void deliveryFinished(Duration duration) {
        deliveryDuration.record(duration);
        activeDeliveries.decrementAndGet();
    }
}