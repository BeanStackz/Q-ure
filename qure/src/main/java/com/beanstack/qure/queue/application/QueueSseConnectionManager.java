package com.beanstack.qure.queue.application;

import com.beanstack.qure.queue.api.dto.QueueUpdateMessage;

import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class QueueSseConnectionManager {

    private static final long SSE_TIMEOUT = 30 * 60 * 1000L;

    /*
     * Daily Queue ID -> (Connection ID -> SSE Emitter)
     */

    @Scheduled(fixedRate = 25000)
    public void heartbeat() {
        sendHeartbeats();
    }
    private final Map<UUID, Map<UUID, SseEmitter>> connections =
            new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID dailyQueueId) {

        UUID connectionId = UUID.randomUUID();

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);

        connections.compute(
                dailyQueueId,
                (id, existingConnections) -> {
                    Map<UUID, SseEmitter> queueConnections =
                            existingConnections != null
                                    ? existingConnections
                                    : new ConcurrentHashMap<>();

                    queueConnections.put(connectionId, emitter);

                    return queueConnections;
                }
        );

        emitter.onCompletion(
                () -> removeConnection(dailyQueueId, connectionId)
        );

        emitter.onTimeout(() -> {
            log.debug("SSE connection timed out: {}", connectionId);
            emitter.complete();
            removeConnection(dailyQueueId, connectionId);
        });

        emitter.onError(error -> {
            log.debug(
                    "SSE connection error. ConnectionId={}, Error={}",
                    connectionId,
                    error.getMessage()
            );

            removeConnection(dailyQueueId, connectionId);
        });

        try {
            emitter.send(
                    SseEmitter.event()
                            .name("CONNECTED")
                            .data(new QueueUpdateMessage(
                                    "CONNECTED",
                                    OffsetDateTime.now()
                            ))
            );
        } catch (IOException exception) {
            removeConnection(dailyQueueId, connectionId);
            emitter.completeWithError(exception);
        }

        log.debug(
                "SSE client connected. QueueId={}, ConnectionId={}",
                dailyQueueId,
                connectionId
        );

        return emitter;
    }

    public void publishQueueUpdate(
            UUID dailyQueueId,
            OffsetDateTime occurredAt
    ) {

        Map<UUID, SseEmitter> queueConnections =
                connections.get(dailyQueueId);

        if (queueConnections == null || queueConnections.isEmpty()) {
            return;
        }

        QueueUpdateMessage message = new QueueUpdateMessage(
                "QUEUE_UPDATED",
                occurredAt
        );

        for (Map.Entry<UUID, SseEmitter> entry :
                queueConnections.entrySet()) {

            UUID connectionId = entry.getKey();
            SseEmitter emitter = entry.getValue();

            try {
                emitter.send(
                        SseEmitter.event()
                                .name("QUEUE_UPDATED")
                                .data(message)
                );

            } catch (IOException | IllegalStateException exception) {

                log.debug(
                        "Unable to publish SSE event. ConnectionId={}",
                        connectionId
                );

                removeConnection(dailyQueueId, connectionId);
                emitter.completeWithError(exception);
            }
        }
    }

    public void sendHeartbeats() {

        for (Map.Entry<UUID, Map<UUID, SseEmitter>> queueEntry :
                connections.entrySet()) {

            UUID dailyQueueId = queueEntry.getKey();

            for (Map.Entry<UUID, SseEmitter> connectionEntry :
                    queueEntry.getValue().entrySet()) {

                UUID connectionId = connectionEntry.getKey();
                SseEmitter emitter = connectionEntry.getValue();

                try {
                    emitter.send(
                            SseEmitter.event().comment("heartbeat")
                    );

                } catch (IOException | IllegalStateException exception) {

                    removeConnection(dailyQueueId, connectionId);
                    emitter.completeWithError(exception);
                }
            }
        }
    }

    private void removeConnection(
            UUID dailyQueueId,
            UUID connectionId
    ) {

        connections.computeIfPresent(
                dailyQueueId,
                (id, queueConnections) -> {
                    queueConnections.remove(connectionId);

                    return queueConnections.isEmpty()
                            ? null
                            : queueConnections;
                }
        );

        log.debug(
                "SSE client disconnected. QueueId={}, ConnectionId={}",
                dailyQueueId,
                connectionId
        );
    }

    public int getConnectionCount(UUID dailyQueueId) {

        Map<UUID, SseEmitter> queueConnections =
                connections.get(dailyQueueId);

        return queueConnections == null
                ? 0
                : queueConnections.size();
    }
}