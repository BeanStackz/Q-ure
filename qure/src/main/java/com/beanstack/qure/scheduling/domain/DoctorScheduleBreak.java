package com.beanstack.qure.scheduling.domain;

import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "doctor_schedule_breaks")
public class DoctorScheduleBreak {

    @Id
    private UUID id;

    @Column(name = "weekly_schedule_id", nullable = false)
    private UUID weeklyScheduleId;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DoctorScheduleBreak() {
    }

    public DoctorScheduleBreak(
            UUID weeklyScheduleId,
            LocalTime startTime,
            LocalTime endTime) {

        this.weeklyScheduleId = weeklyScheduleId;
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

    public void updateBreak(LocalTime startTime, LocalTime endTime) {
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public UUID getId() {
        return id;
    }

    public UUID getWeeklyScheduleId() {
        return weeklyScheduleId;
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