CREATE TABLE patient_profiles (
    id UUID PRIMARY KEY,

    user_id UUID NOT NULL UNIQUE,

    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,

    date_of_birth DATE,
    gender VARCHAR(30),

    phone_number VARCHAR(20),

    address_line VARCHAR(255),
    city VARCHAR(100),
    state VARCHAR(100),
    postal_code VARCHAR(15),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_patient_profiles_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_patient_profile_gender
        CHECK (
            gender IS NULL OR gender IN (
                'MALE',
                'FEMALE',
                'NON_BINARY',
                'PREFER_NOT_TO_SAY'
            )
        )
);

CREATE INDEX idx_patient_profiles_name
    ON patient_profiles(first_name, last_name);