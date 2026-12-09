package com.beanstack.qure.consultation.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "clinical_record_amendments")
public class ClinicalRecordAmendment {

    @Id
    private UUID id;

    @Column(name = "consultation_id", nullable = false)
    private UUID consultationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 30)
    private ClinicalAmendmentTargetType targetType;

    @Column(name = "target_record_id", nullable = false)
    private UUID targetRecordId;

    @Column(name = "amendment_text", nullable = false, columnDefinition = "TEXT")
    private String amendmentText;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(name = "authored_by_user_id", nullable = false)
    private UUID authoredByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ClinicalRecordAmendment() {
    }

    public ClinicalRecordAmendment(
            UUID consultationId,
            ClinicalAmendmentTargetType targetType,
            UUID targetRecordId,
            String amendmentText,
            String reason,
            UUID authoredByUserId
    ) {
        this.consultationId = consultationId;
        this.targetType = targetType;
        this.targetRecordId = targetRecordId;
        this.amendmentText = amendmentText;
        this.reason = reason;
        this.authoredByUserId = authoredByUserId;
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getConsultationId() {
        return consultationId;
    }

    public ClinicalAmendmentTargetType getTargetType() {
        return targetType;
    }

    public UUID getTargetRecordId() {
        return targetRecordId;
    }

    public String getAmendmentText() {
        return amendmentText;
    }

    public String getReason() {
        return reason;
    }

    public UUID getAuthoredByUserId() {
        return authoredByUserId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}