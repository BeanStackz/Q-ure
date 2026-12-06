
package com.beanstack.qure.queue.application;

import com.beanstack.qure.queue.api.dto.QueueUpdateMessage;
import com.beanstack.qure.queue.config.QueueSseProperties;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.scheduling.annotation.Scheduled;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
@RequiredArgsConstructor
public class QueueSseConnectionManager {

    private final QueueSseProperties properties;

    /*
     * All modifications and snapshots of this map are protected
     * by synchronized blocks.
     */
    private final Map<UUID, Map<UUID, SseEmitter>> connections =
            new HashMap<>();

    private int totalConnections = 0;

    public SseEmitter subscribe(UUID dailyQueueId) {
        Objects.requireNonNull(dailyQueueId, "dailyQueueId must not be null");

        UUID connectionId = UUID.randomUUID();

        SseEmitter emitter = new SseEmitter(
                properties.timeoutMillis()
        );

        AtomicBoolean removed = new AtomicBoolean(false);

        synchronized (this) {

            Map<UUID, SseEmitter> queueConnections =
                    connections.computeIfAbsent(
                            dailyQueueId,
                            ignored -> new HashMap<>()
                    );

            if (totalConnections >= properties.maxTotalConnections()) {

                if (queueConnections.isEmpty()) {
                    connections.remove(dailyQueueId);
                }

                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Maximum SSE connections reached"
                );
            }

            if (queueConnections.size()
                    >= properties.maxConnectionsPerQueue()) {

                if (queueConnections.isEmpty()) {
                    connections.remove(dailyQueueId);
                }

                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Maximum connections reached for this queue"
                );
            }

            queueConnections.put(connectionId, emitter);
            totalConnections++;
        }

        emitter.onCompletion(() ->
                removeConnection(dailyQueueId, connectionId, removed)
        );

        emitter.onTimeout(() -> {
            removeConnection(dailyQueueId, connectionId, removed);
            emitter.complete();
        });

        emitter.onError(exception ->
                removeConnection(dailyQueueId, connectionId, removed)
        );

        try {
            emitter.send(
                    SseEmitter.event()
                            .name("CONNECTED")
                            .data(new QueueUpdateMessage(
                                    "CONNECTED",
                                    OffsetDateTime.now()
                            ))
            );
        } catch (IOException | IllegalStateException exception) {

            removeConnection(dailyQueueId, connectionId, removed);

            emitter.completeWithError(exception);

            log.debug(
                    "Unable to establish SSE connection: {}",
                    connectionId,
                    exception
            );
            return emitter;
        }

        log.debug(
                "SSE connection registered. Queue={}, Connection={}, Total={}",
                dailyQueueId,
                connectionId,
                getTotalConnectionCount()
        );

        return emitter;
    }

    public void publishQueueUpdate(
            UUID dailyQueueId,
            OffsetDateTime occurredAt
    ) {
        Objects.requireNonNull(dailyQueueId, "dailyQueueId must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");

        List<Map.Entry<UUID, SseEmitter>> queueConnections;

        synchronized (this) {

            Map<UUID, SseEmitter> current =
                    connections.get(dailyQueueId);

            if (current == null || current.isEmpty()) {
                return;
            }

            queueConnections = new ArrayList<>(current.entrySet());
        }

        QueueUpdateMessage message = new QueueUpdateMessage(
                "QUEUE_UPDATED",
                occurredAt
        );

        for (Map.Entry<UUID, SseEmitter> connection
                : queueConnections) {

            try {
                connection.getValue().send(
                        SseEmitter.event()
                                .name("QUEUE_UPDATED")
                                .data(message)
                );
            } catch (IOException | IllegalStateException exception) {

                removeConnection(
                        dailyQueueId,
                        connection.getKey(),
                        null
                );

                connection.getValue().completeWithError(exception);

                log.debug(
                        "Removed failed SSE connection: {}",
                        connection.getKey()
                );
            }
        }
    }

    @Scheduled(
            fixedRateString =
                    "${app.queue.sse.heartbeat-interval-millis:25000}"
    )
    public void sendHeartbeats() {

        List<Map.Entry<UUID, HashMap<UUID, SseEmitter>>> queueSnapshots;

        synchronized (this) {

            queueSnapshots = connections.entrySet()
                    .stream()
                    .map(entry -> Map.entry(
                            entry.getKey(),
                            new HashMap<>(entry.getValue())
                    ))
                    .toList();
        }

        for (Map.Entry<UUID, HashMap<UUID, SseEmitter>> queue
                : queueSnapshots) {

            for (Map.Entry<UUID, SseEmitter> connection
                    : queue.getValue().entrySet()) {

                try {
                    connection.getValue().send(
                            SseEmitter.event().comment("heartbeat")
                    );
                } catch (IOException | IllegalStateException exception) {

                    removeConnection(
                            queue.getKey(),
                            connection.getKey(),
                            null
                    );

                    connection.getValue().completeWithError(exception);
                }
            }
        }
    }

    private void removeConnection(
            UUID dailyQueueId,
            UUID connectionId,
            AtomicBoolean removed
    ) {

        if (removed != null && !removed.compareAndSet(false, true)) {
            return;
        }

        synchronized (this) {

            Map<UUID, SseEmitter> queueConnections =
                    connections.get(dailyQueueId);

            if (queueConnections == null) {
                return;
            }

            SseEmitter deleted = queueConnections.remove(connectionId);

            if (deleted != null) {
                totalConnections--;
            }

            if (queueConnections.isEmpty()) {
                connections.remove(dailyQueueId);
            }
        }
    }

    public synchronized int getTotalConnectionCount() {
        return totalConnections;
    }

    public synchronized int getConnectionCount(UUID dailyQueueId) {
        Objects.requireNonNull(dailyQueueId, "dailyQueueId must not be null");

        Map<UUID, SseEmitter> queueConnections =
                connections.get(dailyQueueId);

        return queueConnections == null
                ? 0
                : queueConnections.size();
    }

    @PreDestroy
    public void shutdown() {

        List<SseEmitter> activeEmitters;

        synchronized (this) {

            activeEmitters = connections.values()
                    .stream()
                    .flatMap(queue -> queue.values().stream())
                    .toList();

            connections.clear();
            totalConnections = 0;
        }

        log.info(
                "Closing {} active SSE connections during shutdown",
                activeEmitters.size()
        );

        activeEmitters.forEach(SseEmitter::complete);
    }


    @Scheduled(
            fixedRateString =
                    "${app.queue.sse.sync-interval-millis:60000}"
    )
    public void sendSyncSignals() {

        List<Map.Entry<UUID, HashMap<UUID, SseEmitter>>> snapshots;

        synchronized (this) {
            snapshots = connections.entrySet()
                    .stream()
                    .map(entry -> Map.entry(
                            entry.getKey(),
                            new HashMap<>(entry.getValue())
                    ))
                    .toList();
        }

        OffsetDateTime now = OffsetDateTime.now();

        for (Map.Entry<UUID, HashMap<UUID, SseEmitter>> queue
                : snapshots) {

            for (Map.Entry<UUID, SseEmitter> connection
                    : queue.getValue().entrySet()) {

                try {
                    connection.getValue().send(
                            SseEmitter.event()
                                    .name("SYNC_REQUIRED")
                                    .data(new QueueUpdateMessage(
                                            "SYNC_REQUIRED",
                                            now
                                    ))
                    );

                } catch (IOException | IllegalStateException exception) {

                    removeConnection(
                            queue.getKey(),
                            connection.getKey(),
                            null
                    );

                    connection.getValue().completeWithError(exception);
                }
            }
        }
    }

}
