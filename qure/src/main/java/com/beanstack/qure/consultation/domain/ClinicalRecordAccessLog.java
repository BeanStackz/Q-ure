package com.beanstack.qure.consultation.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "clinical_record_access_logs")
public class ClinicalRecordAccessLog {

    @Id
    private UUID id;

    @Column(name = "consultation_id", nullable = false)
    private UUID consultationId;

    @Column(name = "accessed_by_user_id", nullable = false)
    private UUID accessedByUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "accessor_role", nullable = false, length = 20)
    private ClinicalRecordAccessorRole accessorRole;

    @Column(name = "access_type", nullable = false, length = 30)
    private String accessType;

    @Column(name = "accessed_at", nullable = false, updatable = false)
    private Instant accessedAt;

    protected ClinicalRecordAccessLog() {
    }

    public ClinicalRecordAccessLog(
            UUID consultationId,
            UUID accessedByUserId,
            ClinicalRecordAccessorRole accessorRole
    ) {
        this.consultationId = consultationId;
        this.accessedByUserId = accessedByUserId;
        this.accessorRole = accessorRole;
        this.accessType = "DETAILS_VIEWED";
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        if (accessedAt == null) {
            accessedAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getConsultationId() {
        return consultationId;
    }

    public UUID getAccessedByUserId() {
        return accessedByUserId;
    }

    public ClinicalRecordAccessorRole getAccessorRole() {
        return accessorRole;
    }

    public String getAccessType() {
        return accessType;
    }

    public Instant getAccessedAt() {
        return accessedAt;
    }
}