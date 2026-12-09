
package com.beanstack.qure.consultation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consultations")
public class Consultation {

    @Id
    private UUID id;

    @Column(name = "appointment_id", nullable = false, unique = true)
    private UUID appointmentId;

    @Column(name = "patient_profile_id", nullable = false)
    private UUID patientProfileId;

    @Column(name = "doctor_profile_id", nullable = false)
    private UUID doctorProfileId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ConsultationStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Consultation() {
    }

    public Consultation(
            UUID appointmentId,
            UUID patientProfileId,
            UUID doctorProfileId,
            Instant startedAt
    ) {
        this.appointmentId = appointmentId;
        this.patientProfileId = patientProfileId;
        this.doctorProfileId = doctorProfileId;
        this.startedAt = startedAt;
        this.status = ConsultationStatus.IN_PROGRESS;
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

    public void complete(Instant completedAt) {
        if (status != ConsultationStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "Only ongoing consultations can be completed"
            );
        }

        if (completedAt.isBefore(startedAt)) {
            throw new IllegalArgumentException(
                    "Completion time cannot be before consultation start"
            );
        }

        this.status = ConsultationStatus.COMPLETED;
        this.completedAt = completedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAppointmentId() {
        return appointmentId;
    }

    public UUID getPatientProfileId() {
        return patientProfileId;
    }

    public UUID getDoctorProfileId() {
        return doctorProfileId;
    }

    public ConsultationStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
