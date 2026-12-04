package com.beanstack.qure.queue.application;

import com.beanstack.qure.queue.application.event.QueueUpdatedEvent;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class QueueEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publish(
            UUID dailyQueueId,
            UUID doctorProfileId,
            OffsetDateTime occurredAt
    ) {

        QueueUpdatedEvent event = new QueueUpdatedEvent(
                dailyQueueId,
                doctorProfileId,
                occurredAt
        );

        applicationEventPublisher.publishEvent(event);
    }
}