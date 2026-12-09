CREATE TABLE consultation_vitals (
    id UUID PRIMARY KEY,

    consultation_id UUID NOT NULL UNIQUE,
    recorded_by_user_id UUID NOT NULL,

    systolic_bp INTEGER,
    diastolic_bp INTEGER,
    heart_rate INTEGER,
    temperature_celsius NUMERIC(5, 2),
    respiratory_rate INTEGER,
    oxygen_saturation NUMERIC(5, 2),

    height_cm NUMERIC(6, 2),
    weight_kg NUMERIC(6, 2),
    bmi NUMERIC(5, 2),

    recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_vitals_consultation
        FOREIGN KEY (consultation_id)
        REFERENCES consultations(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_vitals_recorder
        FOREIGN KEY (recorded_by_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_vitals_blood_pressure
        CHECK (
            (systolic_bp IS NULL AND diastolic_bp IS NULL)
            OR
            (
                systolic_bp IS NOT NULL
                AND diastolic_bp IS NOT NULL
                AND systolic_bp > diastolic_bp
            )
        ),

    CONSTRAINT chk_vitals_systolic
        CHECK (systolic_bp IS NULL OR systolic_bp BETWEEN 40 AND 300),

    CONSTRAINT chk_vitals_diastolic
        CHECK (diastolic_bp IS NULL OR diastolic_bp BETWEEN 20 AND 200),

    CONSTRAINT chk_vitals_heart_rate
        CHECK (heart_rate IS NULL OR heart_rate BETWEEN 20 AND 300),

    CONSTRAINT chk_vitals_temperature
        CHECK (
            temperature_celsius IS NULL
            OR temperature_celsius BETWEEN 25 AND 45
        ),

    CONSTRAINT chk_vitals_respiratory_rate
        CHECK (
            respiratory_rate IS NULL
            OR respiratory_rate BETWEEN 1 AND 100
        ),

    CONSTRAINT chk_vitals_oxygen_saturation
        CHECK (
            oxygen_saturation IS NULL
            OR oxygen_saturation BETWEEN 0 AND 100
        ),

    CONSTRAINT chk_vitals_height
        CHECK (height_cm IS NULL OR height_cm BETWEEN 20 AND 250),

    CONSTRAINT chk_vitals_weight
        CHECK (weight_kg IS NULL OR weight_kg BETWEEN 0.20 AND 500),

    CONSTRAINT chk_vitals_bmi
        CHECK (bmi IS NULL OR bmi BETWEEN 0.01 AND 200),

    CONSTRAINT chk_vitals_height_weight_pair
        CHECK (
            (height_cm IS NULL AND weight_kg IS NULL AND bmi IS NULL)
            OR
            (height_cm IS NOT NULL AND weight_kg IS NOT NULL AND bmi IS NOT NULL)
        )
);

CREATE INDEX idx_consultation_vitals_recorded_by
    ON consultation_vitals(recorded_by_user_id);

CREATE INDEX idx_consultation_vitals_recorded_at
    ON consultation_vitals(recorded_at);