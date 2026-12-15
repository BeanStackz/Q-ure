ALTER TABLE ai_summary_generations
    ADD COLUMN estimated_input_cost NUMERIC(18, 10),
    ADD COLUMN estimated_output_cost NUMERIC(18, 10),
    ADD COLUMN estimated_total_cost NUMERIC(18, 10),
    ADD COLUMN cost_currency VARCHAR(3);

ALTER TABLE ai_summary_generations
    ADD CONSTRAINT chk_ai_generation_cost_non_negative
    CHECK (
        (estimated_input_cost IS NULL OR estimated_input_cost >= 0)
        AND (estimated_output_cost IS NULL OR estimated_output_cost >= 0)
        AND (estimated_total_cost IS NULL OR estimated_total_cost >= 0)
    );

ALTER TABLE ai_summary_generations
    ADD CONSTRAINT chk_ai_generation_cost_consistent
    CHECK (
        estimated_total_cost IS NULL
        OR (
            estimated_input_cost IS NOT NULL
            AND estimated_output_cost IS NOT NULL
            AND estimated_total_cost =
                estimated_input_cost + estimated_output_cost
            AND cost_currency IS NOT NULL
        )
    );