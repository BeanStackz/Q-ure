CREATE TABLE doctor_weekly_schedules (
    id UUID PRIMARY KEY,

    doctor_profile_id UUID NOT NULL,

    day_of_week VARCHAR(15) NOT NULL,

    start_time TIME NOT NULL,
    end_time TIME NOT NULL,

    slot_duration_minutes SMALLINT NOT NULL,
    buffer_minutes INTEGER NOT NULL DEFAULT 0,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_weekly_schedule_doctor
        FOREIGN KEY (doctor_profile_id)
        REFERENCES doctor_profiles(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_schedule_day
        CHECK (
            day_of_week IN (
                'MONDAY', 'TUESDAY', 'WEDNESDAY',
                'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'
            )
        ),

    CONSTRAINT chk_schedule_time
        CHECK (start_time < end_time),

    CONSTRAINT chk_slot_duration
        CHECK (slot_duration_minutes BETWEEN 5 AND 240),

    CONSTRAINT chk_buffer_duration
        CHECK (buffer_minutes BETWEEN 0 AND 60)
);

CREATE INDEX idx_doctor_weekly_schedule
    ON doctor_weekly_schedules(
        doctor_profile_id,
        day_of_week,
        active
    );


CREATE TABLE doctor_schedule_breaks (
    id UUID PRIMARY KEY,

    weekly_schedule_id UUID NOT NULL,

    start_time TIME NOT NULL,
    end_time TIME NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_schedule_break
        FOREIGN KEY (weekly_schedule_id)
        REFERENCES doctor_weekly_schedules(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_schedule_break_time
        CHECK (start_time < end_time)
);

CREATE INDEX idx_schedule_breaks
    ON doctor_schedule_breaks(weekly_schedule_id);