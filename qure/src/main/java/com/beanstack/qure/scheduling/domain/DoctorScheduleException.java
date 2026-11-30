package com.beanstack.qure.scheduling.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "doctor_schedule_exceptions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_doctor_schedule_exception_date",
                        columnNames = {"doctor_profile_id", "exception_date"}
                )
        }
)
public class DoctorScheduleException {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "doctor_profile_id", nullable = false)
    private UUID doctorProfileId;

    @Column(name = "exception_date", nullable = false)
    private LocalDate exceptionDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "exception_type", nullable = false, length = 30)
    private ScheduleExceptionType exceptionType;

    @Column(length = 500)
    private String reason;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DoctorScheduleException() {
    }

    public DoctorScheduleException(
            UUID doctorProfileId,
            LocalDate exceptionDate,
            ScheduleExceptionType exceptionType,
            String reason
    ) {
        this.doctorProfileId = doctorProfileId;
        this.exceptionDate = exceptionDate;
        this.exceptionType = exceptionType;
        this.reason = reason;
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void updateException(
            LocalDate exceptionDate,
            ScheduleExceptionType exceptionType,
            String reason
    ) {
        this.exceptionDate = exceptionDate;
        this.exceptionType = exceptionType;
        this.reason = reason;
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDoctorProfileId() {
        return doctorProfileId;
    }

    public LocalDate getExceptionDate() {
        return exceptionDate;
    }

    public ScheduleExceptionType getExceptionType() {
        return exceptionType;
    }

    public String getReason() {
        return reason;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}