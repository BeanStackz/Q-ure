
CREATE TABLE ai_summary_sources (
    id UUID PRIMARY KEY,

    summary_generation_id UUID NOT NULL,
    consultation_id UUID NOT NULL,

    -- Fingerprint of this individual consultation's source context.
    source_fingerprint VARCHAR(128) NOT NULL,

    captured_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_ai_summary_source_generation
        FOREIGN KEY (summary_generation_id)
        REFERENCES ai_summary_generations(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_ai_summary_source_consultation
        FOREIGN KEY (consultation_id)
        REFERENCES consultations(id)
        ON DELETE RESTRICT,

    CONSTRAINT uq_ai_summary_source
        UNIQUE (summary_generation_id, consultation_id)
);

CREATE INDEX idx_ai_summary_sources_generation
    ON ai_summary_sources(summary_generation_id);

CREATE INDEX idx_ai_summary_sources_consultation
    ON ai_summary_sources(consultation_id);
