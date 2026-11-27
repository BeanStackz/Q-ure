CREATE TABLE patient_allergies (
    id UUID PRIMARY KEY,
    patient_profile_id UUID NOT NULL,

    substance VARCHAR(150) NOT NULL,
    reaction VARCHAR(255),
    severity VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN',
    notes TEXT,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_patient_allergies_profile
        FOREIGN KEY (patient_profile_id)
        REFERENCES patient_profiles(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_patient_allergy_severity
        CHECK (severity IN ('MILD', 'MODERATE', 'SEVERE', 'UNKNOWN'))
);

CREATE INDEX idx_patient_allergies_profile
    ON patient_allergies(patient_profile_id);


CREATE TABLE patient_conditions (
    id UUID PRIMARY KEY,
    patient_profile_id UUID NOT NULL,

    condition_name VARCHAR(150) NOT NULL,
    diagnosis_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    notes TEXT,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_patient_conditions_profile
        FOREIGN KEY (patient_profile_id)
        REFERENCES patient_profiles(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_patient_condition_status
        CHECK (status IN ('ACTIVE', 'RESOLVED', 'CHRONIC'))
);

CREATE INDEX idx_patient_conditions_profile
    ON patient_conditions(patient_profile_id);


CREATE TABLE patient_medications (
    id UUID PRIMARY KEY,
    patient_profile_id UUID NOT NULL,

    medication_name VARCHAR(150) NOT NULL,
    dosage VARCHAR(100) NOT NULL,
    frequency VARCHAR(100) NOT NULL,
    route VARCHAR(50),

    start_date DATE NOT NULL,
    end_date DATE,

    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    notes TEXT,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_patient_medications_profile
        FOREIGN KEY (patient_profile_id)
        REFERENCES patient_profiles(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_patient_medication_status
        CHECK (status IN ('ACTIVE', 'DISCONTINUED', 'COMPLETED')),

    CONSTRAINT chk_patient_medication_dates
        CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE INDEX idx_patient_medications_profile
    ON patient_medications(patient_profile_id);