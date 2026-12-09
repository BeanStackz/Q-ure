CREATE TABLE prescriptions (
    id UUID PRIMARY KEY,

    consultation_id UUID NOT NULL UNIQUE,
    prescribed_by_user_id UUID NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finalized_at TIMESTAMPTZ,

    CONSTRAINT fk_prescription_consultation
        FOREIGN KEY (consultation_id)
        REFERENCES consultations(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_prescription_doctor
        FOREIGN KEY (prescribed_by_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_prescription_status
        CHECK (status IN ('DRAFT', 'FINALIZED')),

    CONSTRAINT chk_prescription_finalization
        CHECK (
            (status = 'DRAFT' AND finalized_at IS NULL)
            OR
            (status = 'FINALIZED' AND finalized_at IS NOT NULL)
        )
);

CREATE TABLE prescription_items (
    id UUID PRIMARY KEY,

    prescription_id UUID NOT NULL,

    medicine_name VARCHAR(255) NOT NULL,
    strength VARCHAR(100) NOT NULL,
    dosage VARCHAR(100) NOT NULL,
    route VARCHAR(50) NOT NULL,
    frequency VARCHAR(100) NOT NULL,

    duration_days INTEGER NOT NULL,
    quantity INTEGER NOT NULL,

    instructions TEXT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_prescription_item_prescription
        FOREIGN KEY (prescription_id)
        REFERENCES prescriptions(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_prescription_item_duration
        CHECK (duration_days BETWEEN 1 AND 3650),

    CONSTRAINT chk_prescription_item_quantity
        CHECK (quantity BETWEEN 1 AND 10000),

    CONSTRAINT chk_prescription_item_medicine_name
        CHECK (LENGTH(TRIM(medicine_name)) > 0),

    CONSTRAINT chk_prescription_item_strength
        CHECK (LENGTH(TRIM(strength)) > 0),

    CONSTRAINT chk_prescription_item_dosage
        CHECK (LENGTH(TRIM(dosage)) > 0),

    CONSTRAINT chk_prescription_item_route
        CHECK (LENGTH(TRIM(route)) > 0),

    CONSTRAINT chk_prescription_item_frequency
        CHECK (LENGTH(TRIM(frequency)) > 0)
);

CREATE INDEX idx_prescriptions_prescribed_by
    ON prescriptions(prescribed_by_user_id);

CREATE INDEX idx_prescription_items_prescription
    ON prescription_items(prescription_id);