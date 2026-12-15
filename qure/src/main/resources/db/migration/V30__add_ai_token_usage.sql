ALTER TABLE ai_summary_generations
    ADD COLUMN prompt_tokens INTEGER,
    ADD COLUMN completion_tokens INTEGER,
    ADD COLUMN total_tokens INTEGER;

ALTER TABLE ai_summary_generations
    ADD CONSTRAINT chk_ai_summary_token_usage_non_negative
    CHECK (
        (prompt_tokens IS NULL OR prompt_tokens >= 0)
        AND (completion_tokens IS NULL OR completion_tokens >= 0)
        AND (total_tokens IS NULL OR total_tokens >= 0)
    );

ALTER TABLE ai_summary_generations
    ADD CONSTRAINT chk_ai_summary_token_usage_consistent
    CHECK (
        total_tokens IS NULL
        OR (
            prompt_tokens IS NOT NULL
            AND completion_tokens IS NOT NULL
            AND total_tokens = prompt_tokens + completion_tokens
        )
    );