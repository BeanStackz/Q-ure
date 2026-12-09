
package com.beanstack.qure.consultation.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consultation_diagnoses")
public class ConsultationDiagnosis {

    @Id
    private UUID id;

    @Column(name = "consultation_id", nullable = false)
    private UUID consultationId;

    @Column(name = "diagnosis_name", nullable = false, length = 255)
    private String diagnosisName;

    @Column(name = "diagnosis_code", length = 50)
    private String diagnosisCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "code_system", length = 30)
    private DiagnosisCodeSystem codeSystem;

    @Enumerated(EnumType.STRING)
    @Column(name = "diagnosis_type", nullable = false, length = 20)
    private DiagnosisType diagnosisType;

    @Column(name = "clinical_notes", columnDefinition = "TEXT")
    private String clinicalNotes;

    @Column(name = "created_by_user_id", nullable = false)
    private UUID createdByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ConsultationDiagnosis() {
    }

    public ConsultationDiagnosis(
            UUID consultationId,
            String diagnosisName,
            String diagnosisCode,
            DiagnosisCodeSystem codeSystem,
            DiagnosisType diagnosisType,
            String clinicalNotes,
            UUID createdByUserId
    ) {
        this.consultationId = consultationId;
        this.diagnosisName = diagnosisName;
        this.diagnosisCode = diagnosisCode;
        this.codeSystem = codeSystem;
        this.diagnosisType = diagnosisType;
        this.clinicalNotes = clinicalNotes;
        this.createdByUserId = createdByUserId;
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getConsultationId() { return consultationId; }
    public String getDiagnosisName() { return diagnosisName; }
    public String getDiagnosisCode() { return diagnosisCode; }
    public DiagnosisCodeSystem getCodeSystem() { return codeSystem; }
    public DiagnosisType getDiagnosisType() { return diagnosisType; }
    public String getClinicalNotes() { return clinicalNotes; }
    public UUID getCreatedByUserId() { return createdByUserId; }
    public Instant getCreatedAt() { return createdAt; }
}
