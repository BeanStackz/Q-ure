package com.beanstack.qure.queue.application;

import com.beanstack.qure.queue.application.event.QueueUpdatedEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class QueueUpdatedEventListener {

    private final QueueSseConnectionManager connectionManager;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleQueueUpdated(QueueUpdatedEvent event) {

        log.debug(
                "Publishing queue update. QueueId={}",
                event.dailyQueueId()
        );

        connectionManager.publishQueueUpdate(
                event.dailyQueueId(),
                event.occurredAt()
        );
    }
}