CREATE TABLE doctor_schedule_exceptions (
    id UUID PRIMARY KEY,

    doctor_profile_id UUID NOT NULL,

    exception_date DATE NOT NULL,

    exception_type VARCHAR(30) NOT NULL,

    reason VARCHAR(500),

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_schedule_exception_doctor
        FOREIGN KEY (doctor_profile_id)
        REFERENCES doctor_profiles(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_schedule_exception_type
        CHECK (
            exception_type IN (
                'FULL_DAY_LEAVE',
                'CUSTOM_AVAILABILITY'
            )
        ),

    CONSTRAINT uq_doctor_schedule_exception_date
        UNIQUE (doctor_profile_id, exception_date)
);

CREATE INDEX idx_schedule_exception_doctor_date
    ON doctor_schedule_exceptions(
        doctor_profile_id,
        exception_date,
        active
    );


CREATE TABLE doctor_exception_sessions (
    id UUID PRIMARY KEY,

    exception_id UUID NOT NULL,

    start_time TIME NOT NULL,

    end_time TIME NOT NULL,

    slot_duration_minutes INTEGER NOT NULL,

    buffer_minutes INTEGER NOT NULL DEFAULT 0,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_exception_session
        FOREIGN KEY (exception_id)
        REFERENCES doctor_schedule_exceptions(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_exception_session_time
        CHECK (start_time < end_time),

    CONSTRAINT chk_exception_slot_duration
        CHECK (slot_duration_minutes BETWEEN 5 AND 240),

    CONSTRAINT chk_exception_buffer_duration
        CHECK (buffer_minutes BETWEEN 0 AND 60)
);

CREATE INDEX idx_exception_sessions
    ON doctor_exception_sessions(exception_id, start_time);


CREATE TABLE doctor_exception_breaks (
    id UUID PRIMARY KEY,

    exception_session_id UUID NOT NULL,

    start_time TIME NOT NULL,

    end_time TIME NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_exception_break_session
        FOREIGN KEY (exception_session_id)
        REFERENCES doctor_exception_sessions(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_exception_break_time
        CHECK (start_time < end_time)
);

CREATE INDEX idx_exception_breaks
    ON doctor_exception_breaks(exception_session_id);