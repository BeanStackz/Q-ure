package com.beanstack.qure.queue.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "doctor_queue_entries",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_queue_entry_appointment",
            columnNames = "appointment_id"
        ),
        @UniqueConstraint(
            name = "uq_daily_queue_number",
            columnNames = {"daily_queue_id", "queue_number"}
        )
    }
)
public class DoctorQueueEntry {

    @Id
    private UUID id;

    @Column(name = "daily_queue_id", nullable = false)
    private UUID dailyQueueId;

    @Column(name = "appointment_id", nullable = false)
    private UUID appointmentId;

    @Column(name = "queue_number", nullable = false)
    private int queueNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private QueueEntryStatus status = QueueEntryStatus.WAITING;

    @Column(name = "checked_in_at", nullable = false)
    private OffsetDateTime checkedInAt;

    @Column(name = "called_at")
    private OffsetDateTime calledAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    @Column(name = "skipped_at")
    private OffsetDateTime skippedAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected DoctorQueueEntry() {
    }

    public DoctorQueueEntry(
            UUID dailyQueueId,
            UUID appointmentId,
            int queueNumber,
            OffsetDateTime now
    ) {
        this.id = UUID.randomUUID();
        this.dailyQueueId = dailyQueueId;
        this.appointmentId = appointmentId;
        this.queueNumber = queueNumber;
        this.status = QueueEntryStatus.WAITING;
        this.checkedInAt = now;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void startConsultation(OffsetDateTime now) {
        if (status != QueueEntryStatus.WAITING) {
            throw new IllegalStateException(
                    "Only waiting entries can start consultation"
            );
        }

        this.status = QueueEntryStatus.IN_CONSULTATION;
        this.calledAt = now;
        this.updatedAt = now;
    }

    public void complete(OffsetDateTime now) {
        if (status != QueueEntryStatus.IN_CONSULTATION) {
            throw new IllegalStateException(
                    "Only entries in consultation can be completed"
            );
        }

        this.status = QueueEntryStatus.COMPLETED;
        this.completedAt = now;
        this.updatedAt = now;
    }

    public void skip(OffsetDateTime now) {
        if (status != QueueEntryStatus.WAITING) {
            throw new IllegalStateException(
                    "Only waiting entries can be skipped"
            );
        }

        this.status = QueueEntryStatus.SKIPPED;
        this.skippedAt = now;
        this.updatedAt = now;
    }

    public void markNoShow(OffsetDateTime now) {
        if (status != QueueEntryStatus.WAITING) {
            throw new IllegalStateException(
                    "Only waiting entries can be marked as no-show"
            );
        }

        this.status = QueueEntryStatus.NO_SHOW;
        this.skippedAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDailyQueueId() {
        return dailyQueueId;
    }

    public UUID getAppointmentId() {
        return appointmentId;
    }

    public int getQueueNumber() {
        return queueNumber;
    }

    public QueueEntryStatus getStatus() {
        return status;
    }

    public OffsetDateTime getCheckedInAt() {
        return checkedInAt;
    }

    public OffsetDateTime getCalledAt() {
        return calledAt;
    }

    public OffsetDateTime getCompletedAt() {
        return completedAt;
    }

    public OffsetDateTime getSkippedAt() {
        return skippedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}