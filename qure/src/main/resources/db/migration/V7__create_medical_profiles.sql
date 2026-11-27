CREATE TABLE medical_profiles (
    id UUID PRIMARY KEY,

    patient_profile_id UUID NOT NULL UNIQUE,

    blood_group VARCHAR(20),

    emergency_contact_name VARCHAR(150),
    emergency_contact_phone VARCHAR(20),
    emergency_contact_relationship VARCHAR(50),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_medical_profiles_patient
        FOREIGN KEY (patient_profile_id)
        REFERENCES patient_profiles(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_medical_profiles_blood_group
        CHECK (
            blood_group IS NULL OR blood_group IN (
                'A_POSITIVE',
                'A_NEGATIVE',
                'B_POSITIVE',
                'B_NEGATIVE',
                'AB_POSITIVE',
                'AB_NEGATIVE',
                'O_POSITIVE',
                'O_NEGATIVE',
                'UNKNOWN'
            )
        )
);

CREATE INDEX idx_medical_profiles_patient
    ON medical_profiles(patient_profile_id);