
-- Corrections are stored separately.
-- Original clinical records are never overwritten by an amendment.

CREATE TABLE clinical_record_amendments (
    id UUID PRIMARY KEY,

    consultation_id UUID NOT NULL
        REFERENCES consultations(id)
        ON DELETE RESTRICT,

    target_type VARCHAR(30) NOT NULL,

    target_record_id UUID NOT NULL,

    amendment_text TEXT NOT NULL,

    reason VARCHAR(1000) NOT NULL,

    authored_by_user_id UUID NOT NULL
        REFERENCES users(id)
        ON DELETE RESTRICT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_clinical_amendment_target_type
        CHECK (
            target_type IN (
                'CLINICAL_NOTE',
                'DIAGNOSIS',
                'VITALS',
                'PRESCRIPTION'
            )
        ),

    CONSTRAINT chk_clinical_amendment_text
        CHECK (LENGTH(TRIM(amendment_text)) > 0),

    CONSTRAINT chk_clinical_amendment_reason
        CHECK (LENGTH(TRIM(reason)) > 0)
);

CREATE INDEX idx_clinical_amendments_consultation
    ON clinical_record_amendments(consultation_id, created_at DESC);

CREATE INDEX idx_clinical_amendments_author
    ON clinical_record_amendments(authored_by_user_id);


-- Tracks access to detailed consultation records.

CREATE TABLE clinical_record_access_logs (
    id UUID PRIMARY KEY,

    consultation_id UUID NOT NULL
        REFERENCES consultations(id)
        ON DELETE RESTRICT,

    accessed_by_user_id UUID NOT NULL
        REFERENCES users(id)
        ON DELETE RESTRICT,

    accessor_role VARCHAR(20) NOT NULL,

    access_type VARCHAR(30) NOT NULL DEFAULT 'DETAILS_VIEWED',

    accessed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_clinical_access_role
        CHECK (accessor_role IN ('DOCTOR', 'PATIENT')),

    CONSTRAINT chk_clinical_access_type
        CHECK (access_type IN ('DETAILS_VIEWED'))
);

CREATE INDEX idx_clinical_access_consultation
    ON clinical_record_access_logs(consultation_id, accessed_at DESC);

CREATE INDEX idx_clinical_access_user
    ON clinical_record_access_logs(accessed_by_user_id, accessed_at DESC);


-- Prevent amendments from being silently edited or deleted.

CREATE FUNCTION prevent_clinical_amendment_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION
        'Clinical amendments are immutable and cannot be updated or deleted';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_clinical_amendments_immutable
BEFORE UPDATE OR DELETE ON clinical_record_amendments
FOR EACH ROW
EXECUTE FUNCTION prevent_clinical_amendment_mutation();


-- Access audit logs are also immutable.

CREATE FUNCTION prevent_clinical_access_log_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION
        'Clinical access logs are immutable and cannot be updated or deleted';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_clinical_access_logs_immutable
BEFORE UPDATE OR DELETE ON clinical_record_access_logs
FOR EACH ROW
EXECUTE FUNCTION prevent_clinical_access_log_mutation();
