package com.beanstack.qure.patient.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "patient_conditions")
public class PatientCondition {

    @Id
    private UUID id;

    @Column(name = "patient_profile_id", nullable = false)
    private UUID patientProfileId;

    @Column(name = "condition_name", nullable = false, length = 150)
    private String conditionName;

    @Column(name = "diagnosis_date")
    private LocalDate diagnosisDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ConditionStatus status;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PatientCondition() {}

    public PatientCondition(UUID patientProfileId) {
        this.patientProfileId = patientProfileId;
    }

    public void update(
            String conditionName,
            LocalDate diagnosisDate,
            ConditionStatus status,
            String notes
    ) {
        this.conditionName = conditionName;
        this.diagnosisDate = diagnosisDate;
        this.status = status;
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
    public String getConditionName() { return conditionName; }
    public LocalDate getDiagnosisDate() { return diagnosisDate; }
    public ConditionStatus getStatus() { return status; }
    public String getNotes() { return notes; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}