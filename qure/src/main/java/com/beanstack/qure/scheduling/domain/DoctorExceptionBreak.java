package com.beanstack.qure.scheduling.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "doctor_exception_breaks")
public class DoctorExceptionBreak {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "exception_session_id", nullable = false)
    private UUID exceptionSessionId;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DoctorExceptionBreak() {
    }

    public DoctorExceptionBreak(
            UUID exceptionSessionId,
            LocalTime startTime,
            LocalTime endTime
    ) {
        this.exceptionSessionId = exceptionSessionId;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        createdAt = Instant.now();
    }

    public void updateBreak(
            LocalTime startTime,
            LocalTime endTime
    ) {
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public UUID getId() {
        return id;
    }

    public UUID getExceptionSessionId() {
        return exceptionSessionId;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}