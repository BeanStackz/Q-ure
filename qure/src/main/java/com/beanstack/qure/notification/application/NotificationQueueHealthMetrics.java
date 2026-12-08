package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.config.NotificationProperties;
import com.beanstack.qure.notification.domain.NotificationStatus;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;

import io.micrometer.core.instrument.MeterRegistry;

import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Component
public class NotificationQueueHealthMetrics {

    private final NotificationOutboxRepository repository;
    private final NotificationProperties properties;

    private final AtomicLong processingJobs = new AtomicLong();
    private final AtomicLong stuckJobs = new AtomicLong();
    private final AtomicLong exhaustedJobs = new AtomicLong();

    public NotificationQueueHealthMetrics(
            NotificationOutboxRepository repository,
            NotificationProperties properties,
            MeterRegistry registry
    ) {

        this.repository = repository;
        this.properties = properties;

        registry.gauge(
                "qure.notification.jobs.processing",
                processingJobs
        );

        registry.gauge(
                "qure.notification.jobs.stuck",
                stuckJobs
        );

        registry.gauge(
                "qure.notification.jobs.exhausted.current",
                exhaustedJobs
        );
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initialize() {
        refresh();
    }

    @Scheduled(fixedDelayString =
            "${app.notification.worker.health-refresh-interval-ms:15000}")
    public void refresh() {

        try {

            OffsetDateTime cutoff = OffsetDateTime.now()
                    .minusMinutes(properties.leaseTimeoutMinutes());

            processingJobs.set(
                    repository.countByStatus(
                            NotificationStatus.PROCESSING
                    )
            );

            stuckJobs.set(
                    repository.countByStatusAndLockedAtBefore(
                            NotificationStatus.PROCESSING,
                            cutoff
                    )
            );

            exhaustedJobs.set(
                    repository.countExhaustedFailedNotifications()
            );

        } catch (Exception exception) {

            log.error(
                    "Unable to refresh notification queue health metrics",
                    exception
            );
        }
    }
}