CREATE TABLE doctor_profiles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,

    display_name VARCHAR(150) NOT NULL,
    specialization VARCHAR(150) NOT NULL,
    qualifications VARCHAR(500) NOT NULL,
    experience_years INTEGER NOT NULL DEFAULT 0,
    bio TEXT,

    department VARCHAR(150),
    consultation_fee NUMERIC(10, 2) NOT NULL DEFAULT 0.00,

    clinic_address TEXT,

    profile_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_doctor_profile_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_doctor_experience
        CHECK (experience_years >= 0),

    CONSTRAINT chk_doctor_fee
        CHECK (consultation_fee >= 0),

    CONSTRAINT chk_doctor_profile_status
        CHECK (
            profile_status IN (
                'PENDING',
                'APPROVED',
                'REJECTED'
            )
        )
);

CREATE INDEX idx_doctor_profiles_specialization
    ON doctor_profiles(specialization);

CREATE INDEX idx_doctor_profiles_department
    ON doctor_profiles(department);

CREATE INDEX idx_doctor_profiles_status
    ON doctor_profiles(profile_status);