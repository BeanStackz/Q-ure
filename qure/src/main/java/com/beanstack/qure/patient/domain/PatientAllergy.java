package com.beanstack.qure.patient.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "patient_allergies")
public class PatientAllergy {

    @Id
    private UUID id;

    @Column(name = "patient_profile_id", nullable = false)
    private UUID patientProfileId;

    @Column(nullable = false, length = 150)
    private String substance;

    @Column(length = 255)
    private String reaction;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AllergySeverity severity;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PatientAllergy() {}

    public PatientAllergy(UUID patientProfileId) {
        this.patientProfileId = patientProfileId;
    }

    public void update(
            String substance,
            String reaction,
            AllergySeverity severity,
            String notes
    ) {
        this.substance = substance;
        this.reaction = reaction;
        this.severity = severity;
        this.notes = notes;
    }

    public void archive() {
        this.active = false;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (id == null) id = UUID.randomUUID();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPatientProfileId() { return patientProfileId; }
    public String getSubstance() { return substance; }
    public String getReaction() { return reaction; }
    public AllergySeverity getSeverity() { return severity; }
    public String getNotes() { return notes; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}