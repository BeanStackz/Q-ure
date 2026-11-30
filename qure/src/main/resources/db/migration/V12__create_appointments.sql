CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE appointments (
    id UUID PRIMARY KEY,

    patient_profile_id UUID NOT NULL,
    doctor_profile_id UUID NOT NULL,

    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',

    consultation_fee NUMERIC(10, 2) NOT NULL,

    reason_for_visit VARCHAR(1000),
    patient_notes TEXT,

    cancellation_reason VARCHAR(1000),
    cancelled_by_user_id UUID,
    cancelled_at TIMESTAMPTZ,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_appointment_patient
        FOREIGN KEY (patient_profile_id)
        REFERENCES patient_profiles(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_appointment_doctor
        FOREIGN KEY (doctor_profile_id)
        REFERENCES doctor_profiles(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_appointment_cancelled_by
        FOREIGN KEY (cancelled_by_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_appointment_time
        CHECK (end_at > start_at),

    CONSTRAINT chk_appointment_fee
        CHECK (consultation_fee >= 0),

    CONSTRAINT chk_appointment_status
        CHECK (
            status IN (
                'SCHEDULED',
                'CHECKED_IN',
                'IN_PROGRESS',
                'COMPLETED',
                'CANCELLED',
                'NO_SHOW'
            )
        )
);

CREATE INDEX idx_appointments_patient
    ON appointments(patient_profile_id, start_at DESC);

CREATE INDEX idx_appointments_doctor
    ON appointments(doctor_profile_id, start_at);

CREATE INDEX idx_appointments_status
    ON appointments(status);

CREATE INDEX idx_appointments_doctor_status_start
    ON appointments(doctor_profile_id, status, start_at);


ALTER TABLE appointments
ADD CONSTRAINT prevent_doctor_appointment_overlap
EXCLUDE USING GIST (
    doctor_profile_id WITH =,
    tstzrange(start_at, end_at, '[)') WITH &&
)
WHERE (
    status IN ('SCHEDULED', 'CHECKED_IN', 'IN_PROGRESS')
);