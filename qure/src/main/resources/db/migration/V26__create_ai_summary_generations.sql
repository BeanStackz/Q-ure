
CREATE TABLE ai_summary_generations (
    id UUID PRIMARY KEY,

    summary_type VARCHAR(30) NOT NULL,

    -- Set for CONSULTATION summaries; NULL for PATIENT_HISTORY.
    consultation_id UUID,

    patient_profile_id UUID NOT NULL,
    doctor_profile_id UUID NOT NULL,

    generated_by_user_id UUID NOT NULL,

    model_name VARCHAR(150) NOT NULL,
    prompt_version VARCHAR(50) NOT NULL,

    -- Hash of the complete clinical context used for generation.
    source_fingerprint VARCHAR(128) NOT NULL,

    generation_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    -- NULL until generation succeeds.
    review_status VARCHAR(20),

    -- Structured summary returned by the AI.
    summary_content JSONB,

    -- Store a safe error code, never raw prompts or clinical context.
    error_code VARCHAR(100),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,

    reviewed_at TIMESTAMPTZ,
    reviewed_by_user_id UUID,
    review_reason VARCHAR(1000),

    CONSTRAINT fk_ai_summary_consultation
        FOREIGN KEY (consultation_id)
        REFERENCES consultations(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_ai_summary_patient
        FOREIGN KEY (patient_profile_id)
        REFERENCES patient_profiles(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_ai_summary_doctor
        FOREIGN KEY (doctor_profile_id)
        REFERENCES doctor_profiles(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_ai_summary_generator
        FOREIGN KEY (generated_by_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_ai_summary_reviewer
        FOREIGN KEY (reviewed_by_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_ai_summary_type
        CHECK (
            (summary_type = 'CONSULTATION' AND consultation_id IS NOT NULL)
            OR
            (summary_type = 'PATIENT_HISTORY' AND consultation_id IS NULL)
        ),

    CONSTRAINT chk_ai_summary_generation_status
        CHECK (
            generation_status IN (
                'PENDING',
                'GENERATING',
                'GENERATED',
                'FAILED'
            )
        ),

    CONSTRAINT chk_ai_summary_review_status
        CHECK (
            review_status IS NULL
            OR review_status IN ('PENDING', 'APPROVED', 'REJECTED')
        ),

    CONSTRAINT chk_ai_summary_generation_result
        CHECK (
            (
                generation_status IN ('PENDING', 'GENERATING')
                AND summary_content IS NULL
                AND completed_at IS NULL
                AND review_status IS NULL
            )
            OR
            (
                generation_status = 'FAILED'
                AND summary_content IS NULL
                AND completed_at IS NOT NULL
                AND review_status IS NULL
            )
            OR
            (
                generation_status = 'GENERATED'
                AND summary_content IS NOT NULL
                AND jsonb_typeof(summary_content) = 'object'
                AND completed_at IS NOT NULL
                AND review_status IS NOT NULL
            )
        ),

    CONSTRAINT chk_ai_summary_review_metadata
        CHECK (
            (
                review_status IS NULL
                AND reviewed_at IS NULL
                AND reviewed_by_user_id IS NULL
            )
            OR
            (
                review_status = 'PENDING'
                AND reviewed_at IS NULL
                AND reviewed_by_user_id IS NULL
            )
            OR
            (
                review_status IN ('APPROVED', 'REJECTED')
                AND reviewed_at IS NOT NULL
                AND reviewed_by_user_id IS NOT NULL
            )
        ),

    CONSTRAINT chk_ai_summary_rejection_reason
        CHECK (
            review_status <> 'REJECTED'
            OR LENGTH(TRIM(review_reason)) > 0
        )
);

CREATE INDEX idx_ai_summary_consultation_latest
    ON ai_summary_generations(consultation_id, created_at DESC)
    WHERE summary_type = 'CONSULTATION';

CREATE INDEX idx_ai_summary_patient_doctor_latest
    ON ai_summary_generations(
        patient_profile_id,
        doctor_profile_id,
        created_at DESC
    )
    WHERE summary_type = 'PATIENT_HISTORY';

CREATE INDEX idx_ai_summary_generator
    ON ai_summary_generations(generated_by_user_id, created_at DESC);

CREATE INDEX idx_ai_summary_review_pending
    ON ai_summary_generations(doctor_profile_id, created_at DESC)
    WHERE generation_status = 'GENERATED'
      AND review_status = 'PENDING';
