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
@Table(name = "prescriptions")
public class Prescription {

    @Id
    private UUID id;

    @Column(name = "consultation_id", nullable = false, unique = true)
    private UUID consultationId;

    @Column(name = "prescribed_by_user_id", nullable = false)
    private UUID prescribedByUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PrescriptionStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "finalized_at")
    private Instant finalizedAt;

    protected Prescription() {
    }

    public Prescription(
            UUID consultationId,
            UUID prescribedByUserId
    ) {
        this.consultationId = consultationId;
        this.prescribedByUserId = prescribedByUserId;
        this.status = PrescriptionStatus.DRAFT;
    }

    public void finalizePrescription(Instant finalizedAt) {
        if (status != PrescriptionStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only draft prescriptions can be finalized"
            );
        }

        this.status = PrescriptionStatus.FINALIZED;
        this.finalizedAt = finalizedAt;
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

    public UUID getId() {
        return id;
    }

    public UUID getConsultationId() {
        return consultationId;
    }

    public UUID getPrescribedByUserId() {
        return prescribedByUserId;
    }

    public PrescriptionStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getFinalizedAt() {
        return finalizedAt;
    }
}