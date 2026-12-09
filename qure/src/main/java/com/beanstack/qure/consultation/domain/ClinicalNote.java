
package com.beanstack.qure.consultation.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "clinical_notes")
public class ClinicalNote {

    @Id
    private UUID id;

    @Column(name = "consultation_id", nullable = false, unique = true)
    private UUID consultationId;

    @Column(name = "chief_complaint", length = 1000)
    private String chiefComplaint;

    @Column(name = "history_of_present_illness", columnDefinition = "TEXT")
    private String historyOfPresentIllness;

    @Column(name = "examination_notes", columnDefinition = "TEXT")
    private String examinationNotes;

    @Column(columnDefinition = "TEXT")
    private String assessment;

    @Column(name = "treatment_plan", columnDefinition = "TEXT")
    private String treatmentPlan;

    @Column(name = "follow_up_instructions", columnDefinition = "TEXT")
    private String followUpInstructions;

    @Column(name = "created_by_user_id", nullable = false)
    private UUID createdByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ClinicalNote() {
    }

    public ClinicalNote(
            UUID consultationId,
            UUID createdByUserId,
            String chiefComplaint,
            String historyOfPresentIllness,
            String examinationNotes,
            String assessment,
            String treatmentPlan,
            String followUpInstructions
    ) {
        this.consultationId = consultationId;
        this.createdByUserId = createdByUserId;
        updateContent(
                chiefComplaint,
                historyOfPresentIllness,
                examinationNotes,
                assessment,
                treatmentPlan,
                followUpInstructions
        );
    }

    public void updateContent(
            String chiefComplaint,
            String historyOfPresentIllness,
            String examinationNotes,
            String assessment,
            String treatmentPlan,
            String followUpInstructions
    ) {
        this.chiefComplaint = chiefComplaint;
        this.historyOfPresentIllness = historyOfPresentIllness;
        this.examinationNotes = examinationNotes;
        this.assessment = assessment;
        this.treatmentPlan = treatmentPlan;
        this.followUpInstructions = followUpInstructions;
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

    public UUID getId() { return id; }
    public UUID getConsultationId() { return consultationId; }
    public String getChiefComplaint() { return chiefComplaint; }
    public String getHistoryOfPresentIllness() { return historyOfPresentIllness; }
    public String getExaminationNotes() { return examinationNotes; }
    public String getAssessment() { return assessment; }
    public String getTreatmentPlan() { return treatmentPlan; }
    public String getFollowUpInstructions() { return followUpInstructions; }
    public UUID getCreatedByUserId() { return createdByUserId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
