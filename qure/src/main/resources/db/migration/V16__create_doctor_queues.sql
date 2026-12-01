-- One daily queue per doctor per clinic date.
CREATE TABLE doctor_daily_queues (
    id UUID PRIMARY KEY,

    doctor_profile_id UUID NOT NULL,
    queue_date DATE NOT NULL,

    last_queue_number INTEGER NOT NULL DEFAULT 0,

    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_daily_queue_doctor
        FOREIGN KEY (doctor_profile_id)
        REFERENCES doctor_profiles(id)
        ON DELETE RESTRICT,

    CONSTRAINT uq_doctor_daily_queue
        UNIQUE (doctor_profile_id, queue_date),

    CONSTRAINT chk_daily_queue_last_number
        CHECK (last_queue_number >= 0),

    CONSTRAINT chk_daily_queue_status
        CHECK (status IN ('OPEN', 'CLOSED'))
);


-- Individual patient entries in a doctor's daily queue.
CREATE TABLE doctor_queue_entries (
    id UUID PRIMARY KEY,

    daily_queue_id UUID NOT NULL,
    appointment_id UUID NOT NULL,

    queue_number INTEGER NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'WAITING',

    checked_in_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    called_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    skipped_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_queue_entry_daily_queue
        FOREIGN KEY (daily_queue_id)
        REFERENCES doctor_daily_queues(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_queue_entry_appointment
        FOREIGN KEY (appointment_id)
        REFERENCES appointments(id)
        ON DELETE RESTRICT,

    -- An appointment can only enter a queue once.
    CONSTRAINT uq_queue_entry_appointment
        UNIQUE (appointment_id),

    -- Queue numbers cannot be duplicated within a daily queue.
    CONSTRAINT uq_daily_queue_number
        UNIQUE (daily_queue_id, queue_number),

    CONSTRAINT chk_queue_number_positive
        CHECK (queue_number > 0),

    CONSTRAINT chk_queue_entry_status
        CHECK (
            status IN (
                'WAITING',
                'IN_CONSULTATION',
                'COMPLETED',
                'SKIPPED',
                'NO_SHOW'
            )
        )
);


-- Efficient retrieval of a doctor's daily queue.
CREATE INDEX idx_daily_queue_doctor_date
    ON doctor_daily_queues(doctor_profile_id, queue_date);


-- Efficient retrieval of entries in queue order.
CREATE INDEX idx_queue_entries_order
    ON doctor_queue_entries(
        daily_queue_id,
        queue_number
    );


-- Efficient filtering by queue status.
CREATE INDEX idx_queue_entries_status
    ON doctor_queue_entries(
        daily_queue_id,
        status
    );


-- Useful for appointment-to-queue lookups.
CREATE INDEX idx_queue_entries_appointment
    ON doctor_queue_entries(appointment_id);