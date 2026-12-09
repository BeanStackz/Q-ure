
CREATE TABLE clinical_notes (
    id UUID PRIMARY KEY,

    consultation_id UUID NOT NULL UNIQUE,

    chief_complaint VARCHAR(1000),
    history_of_present_illness TEXT,
    examination_notes TEXT,
    assessment TEXT,
    treatment_plan TEXT,
    follow_up_instructions TEXT,

    created_by_user_id UUID NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_clinical_note_consultation
        FOREIGN KEY (consultation_id)
        REFERENCES consultations(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_clinical_note_author
        FOREIGN KEY (created_by_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT
);

CREATE TABLE consultation_diagnoses (
    id UUID PRIMARY KEY,

    consultation_id UUID NOT NULL,

    diagnosis_name VARCHAR(255) NOT NULL,
    diagnosis_code VARCHAR(50),
    code_system VARCHAR(30),

    diagnosis_type VARCHAR(20) NOT NULL DEFAULT 'SECONDARY',
    clinical_notes TEXT,

    created_by_user_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_diagnosis_consultation
        FOREIGN KEY (consultation_id)
        REFERENCES consultations(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_diagnosis_author
        FOREIGN KEY (created_by_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_diagnosis_type
        CHECK (diagnosis_type IN ('PRIMARY', 'SECONDARY')),

    CONSTRAINT chk_diagnosis_code_system
        CHECK (
            code_system IS NULL
            OR code_system IN ('ICD_10', 'ICD_11', 'SNOMED_CT', 'CUSTOM')
        )
);

CREATE INDEX idx_clinical_notes_consultation
    ON clinical_notes(consultation_id);

CREATE INDEX idx_consultation_diagnoses_consultation
    ON consultation_diagnoses(consultation_id);

CREATE UNIQUE INDEX uq_consultation_primary_diagnosis
    ON consultation_diagnoses(consultation_id)
    WHERE diagnosis_type = 'PRIMARY';
