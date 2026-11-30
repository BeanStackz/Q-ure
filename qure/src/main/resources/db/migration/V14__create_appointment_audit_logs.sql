
CREATE TABLE appointment_audit_logs (
    id UUID PRIMARY KEY,

    appointment_id UUID NOT NULL,
    actor_user_id UUID NOT NULL,

    event_type VARCHAR(40) NOT NULL,

    previous_status VARCHAR(30),
    new_status VARCHAR(30),

    reason TEXT,

    related_appointment_id UUID,

    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_appointment_audit_appointment
        FOREIGN KEY (appointment_id)
        REFERENCES appointments(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_appointment_audit_actor
        FOREIGN KEY (actor_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_appointment_audit_related_appointment
        FOREIGN KEY (related_appointment_id)
        REFERENCES appointments(id)
        ON DELETE SET NULL,

    CONSTRAINT chk_appointment_audit_event_type
        CHECK (
            event_type IN (
                'BOOKED',
                'CANCELLED',
                'RESCHEDULED',
                'CHECKED_IN',
                'CONSULTATION_STARTED',
                'COMPLETED',
                'NO_SHOW'
            )
        )
);

CREATE INDEX idx_appointment_audit_appointment_time
    ON appointment_audit_logs(appointment_id, occurred_at DESC);

CREATE INDEX idx_appointment_audit_actor_time
    ON appointment_audit_logs(actor_user_id, occurred_at DESC);

CREATE INDEX idx_appointment_audit_event_type
    ON appointment_audit_logs(event_type);
