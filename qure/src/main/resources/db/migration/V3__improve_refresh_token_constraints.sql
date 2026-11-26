ALTER TABLE refresh_tokens
ADD CONSTRAINT chk_refresh_token_replacement
CHECK (
    replaced_by_token_id IS NULL
    OR replaced_by_token_id <> id
);
CREATE INDEX idx_refresh_tokens_active_family
ON refresh_tokens(family_id)
WHERE revoked_at IS NULL;