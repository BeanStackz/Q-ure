
CREATE TABLE notification_outbox (
    id UUID PRIMARY KEY,

    -- Business event information
    event_type VARCHAR(100) NOT NULL,
    idempotency_key VARCHAR(200) NOT NULL UNIQUE,

    -- Recipient snapshot
    recipient_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    recipient_address VARCHAR(320) NOT NULL,

    -- Delivery configuration
    channel VARCHAR(20) NOT NULL,
    template_key VARCHAR(100) NOT NULL,
    subject VARCHAR(255),

    -- Template variables / event payload
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,

    -- Delivery lifecycle
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    total_attempts INTEGER NOT NULL DEFAULT 0,
    max_attempts INTEGER NOT NULL DEFAULT 5,

    scheduled_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    locked_at TIMESTAMPTZ,
    locked_by VARCHAR(100),

    provider_message_id VARCHAR(255),
    sent_at TIMESTAMPTZ,

    last_error_code VARCHAR(100),
    last_error_message TEXT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_notification_channel
        CHECK (channel IN ('EMAIL', 'SMS')),

    CONSTRAINT chk_notification_status
        CHECK (
            status IN (
                'PENDING',
                'PROCESSING',
                'SENT',
                'RETRY_SCHEDULED',
                'FAILED'
            )
        ),

    CONSTRAINT chk_notification_attempts
        CHECK (
            total_attempts >= 0
            AND max_attempts > 0
            AND total_attempts <= max_attempts
        ),

    CONSTRAINT chk_notification_payload
        CHECK (jsonb_typeof(payload) = 'object'),

    CONSTRAINT chk_notification_processing_lock
        CHECK (
            (status = 'PROCESSING' AND locked_at IS NOT NULL AND locked_by IS NOT NULL)
            OR
            (status <> 'PROCESSING' AND locked_at IS NULL AND locked_by IS NULL)
        )
);

-- Jobs eligible for delivery
CREATE INDEX idx_notification_outbox_ready
ON notification_outbox(next_attempt_at, scheduled_at, created_at)
WHERE status IN ('PENDING', 'RETRY_SCHEDULED');

-- Jobs with an expired processing lease
CREATE INDEX idx_notification_outbox_processing
ON notification_outbox(locked_at)
WHERE status = 'PROCESSING';

-- Recipient notification history
CREATE INDEX idx_notification_outbox_recipient
ON notification_outbox(recipient_user_id, created_at DESC);

-- Event type lookup
CREATE INDEX idx_notification_outbox_event
ON notification_outbox(event_type, created_at DESC);


CREATE TABLE notification_delivery_attempts (
    id UUID PRIMARY KEY,

    notification_id UUID NOT NULL
        REFERENCES notification_outbox(id) ON DELETE RESTRICT,

    attempt_number INTEGER NOT NULL,

    status VARCHAR(20) NOT NULL,

    provider_message_id VARCHAR(255),

    error_code VARCHAR(100),
    error_message TEXT,

    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,

    CONSTRAINT uq_notification_attempt_number
        UNIQUE (notification_id, attempt_number),

    CONSTRAINT chk_delivery_attempt_status
        CHECK (status IN ('PROCESSING', 'SENT', 'FAILED'))
);

CREATE INDEX idx_notification_attempts_notification
ON notification_delivery_attempts(notification_id, attempt_number DESC);
