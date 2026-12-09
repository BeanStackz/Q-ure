package com.beanstack.qure.patient.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "patient_history_access_grants")
public class PatientHistoryAccessGrant {

    @Id
    private UUID id;

    @Column(name = "patient_profile_id", nullable = false)
    private UUID patientProfileId;

    @Column(name = "doctor_profile_id", nullable = false)
    private UUID doctorProfileId;

    @Column(name = "granted_by_user_id", nullable = false)
    private UUID grantedByUserId;

    @Column(name = "consent_version", nullable = false, length = 50)
    private String consentVersion;

    @Column(name = "granted_at", nullable = false, updatable = false)
    private Instant grantedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoked_by_user_id")
    private UUID revokedByUserId;

    protected PatientHistoryAccessGrant() {
    }

    public PatientHistoryAccessGrant(
            UUID patientProfileId,
            UUID doctorProfileId,
            UUID grantedByUserId,
            String consentVersion
    ) {
        this.patientProfileId = patientProfileId;
        this.doctorProfileId = doctorProfileId;
        this.grantedByUserId = grantedByUserId;
        this.consentVersion = consentVersion;
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        if (grantedAt == null) {
            grantedAt = Instant.now();
        }
    }

    public void revoke(UUID revokedByUserId) {
        if (revokedAt != null) {
            throw new IllegalStateException(
                    "History access grant is already revoked"
            );
        }

        this.revokedAt = Instant.now();
        this.revokedByUserId = revokedByUserId;
    }

    public boolean isActive() {
        return revokedAt == null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPatientProfileId() {
        return patientProfileId;
    }

    public UUID getDoctorProfileId() {
        return doctorProfileId;
    }

    public UUID getGrantedByUserId() {
        return grantedByUserId;
    }

    public String getConsentVersion() {
        return consentVersion;
    }

    public Instant getGrantedAt() {
        return grantedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public UUID getRevokedByUserId() {
        return revokedByUserId;
    }
}