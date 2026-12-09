
CREATE TABLE consultations (
    id UUID PRIMARY KEY,

    appointment_id UUID NOT NULL UNIQUE,
    patient_profile_id UUID NOT NULL,
    doctor_profile_id UUID NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'IN_PROGRESS',

    started_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_consultation_appointment
        FOREIGN KEY (appointment_id)
        REFERENCES appointments(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_consultation_patient
        FOREIGN KEY (patient_profile_id)
        REFERENCES patient_profiles(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_consultation_doctor
        FOREIGN KEY (doctor_profile_id)
        REFERENCES doctor_profiles(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_consultation_status
        CHECK (status IN ('IN_PROGRESS', 'COMPLETED')),

    CONSTRAINT chk_consultation_completion
        CHECK (
            (status = 'IN_PROGRESS' AND completed_at IS NULL)
            OR
            (status = 'COMPLETED' AND completed_at IS NOT NULL)
        )
);

CREATE INDEX idx_consultations_patient_started
    ON consultations(patient_profile_id, started_at DESC);

CREATE INDEX idx_consultations_doctor_started
    ON consultations(doctor_profile_id, started_at DESC);

CREATE INDEX idx_consultations_status
    ON consultations(status);
