ALTER TABLE ai_summary_generations
    ADD COLUMN generation_started_at TIMESTAMPTZ,
    ADD COLUMN lease_expires_at TIMESTAMPTZ;

ALTER TABLE ai_summary_generations
    ADD CONSTRAINT chk_ai_generation_lease
    CHECK (
        lease_expires_at IS NULL
        OR generation_started_at IS NOT NULL
    );

CREATE INDEX idx_ai_summary_expired_leases
    ON ai_summary_generations (lease_expires_at)
    WHERE generation_status = 'GENERATING';