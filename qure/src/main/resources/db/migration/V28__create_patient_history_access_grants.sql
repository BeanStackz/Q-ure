
CREATE TABLE patient_history_access_grants (
    id UUID PRIMARY KEY,

    patient_profile_id UUID NOT NULL
        REFERENCES patient_profiles(id)
        ON DELETE RESTRICT,

    doctor_profile_id UUID NOT NULL
        REFERENCES doctor_profiles(id)
        ON DELETE RESTRICT,

    granted_by_user_id UUID NOT NULL
        REFERENCES users(id)
        ON DELETE RESTRICT,

    consent_version VARCHAR(50) NOT NULL,

    granted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    revoked_at TIMESTAMPTZ,

    revoked_by_user_id UUID
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_history_grant_consent_version
        CHECK (LENGTH(TRIM(consent_version)) > 0),

    CONSTRAINT chk_history_grant_revocation
        CHECK (
            (revoked_at IS NULL AND revoked_by_user_id IS NULL)
            OR
            (revoked_at IS NOT NULL AND revoked_by_user_id IS NOT NULL)
        )
);

-- Only one active grant per patient-doctor pair.
-- Revoked grants remain available as historical consent records.
CREATE UNIQUE INDEX uk_patient_history_active_grant
    ON patient_history_access_grants (
        patient_profile_id,
        doctor_profile_id
    )
    WHERE revoked_at IS NULL;

CREATE INDEX idx_patient_history_grants_patient
    ON patient_history_access_grants (
        patient_profile_id,
        granted_at DESC
    );

CREATE INDEX idx_patient_history_grants_doctor
    ON patient_history_access_grants (
        doctor_profile_id,
        granted_at DESC
    );
