package com.beanstack.qure.queue.domain;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "doctor_daily_queues",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_doctor_daily_queue",
            columnNames = {"doctor_profile_id", "queue_date"}
        )
    }
)
public class DoctorDailyQueue {

    @Id
    private UUID id;

    @Column(name = "doctor_profile_id", nullable = false)
    private UUID doctorProfileId;

    @Column(name = "queue_date", nullable = false)
    private LocalDate queueDate;

    @Column(name = "last_queue_number", nullable = false)
    private int lastQueueNumber = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QueueStatus status = QueueStatus.OPEN;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected DoctorDailyQueue() {
    }

    public DoctorDailyQueue(
            UUID doctorProfileId,
            LocalDate queueDate,
            OffsetDateTime now
    ) {
        this.id = UUID.randomUUID();
        this.doctorProfileId = doctorProfileId;
        this.queueDate = queueDate;
        this.lastQueueNumber = 0;
        this.status = QueueStatus.OPEN;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public int allocateNextQueueNumber(OffsetDateTime now) {
        if (status != QueueStatus.OPEN) {
            throw new IllegalStateException(
                    "Cannot allocate a number in a closed queue"
            );
        }

        this.lastQueueNumber++;
        this.updatedAt = now;

        return this.lastQueueNumber;
    }

    public void close(OffsetDateTime now) {

        if (this.status == QueueStatus.CLOSED) {
            throw new IllegalStateException(
                    "Queue is already closed"
            );
        }

        this.status = QueueStatus.CLOSED;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDoctorProfileId() {
        return doctorProfileId;
    }

    public LocalDate getQueueDate() {
        return queueDate;
    }

    public int getLastQueueNumber() {
        return lastQueueNumber;
    }

    public QueueStatus getStatus() {
        return status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void reopen(OffsetDateTime now) {

        if (this.status == QueueStatus.OPEN) {
            throw new IllegalStateException(
                    "Queue is already open"
            );
        }

        this.status = QueueStatus.OPEN;
        this.updatedAt = now;
    }
}