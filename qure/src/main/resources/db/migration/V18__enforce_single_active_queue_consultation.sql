DO $$
DECLARE
    violating_queues TEXT;
BEGIN
    SELECT string_agg(
            format('%s (%s active consultations)', daily_queue_id, active_count),
            ', '
    )
    INTO violating_queues
    FROM (
        SELECT daily_queue_id, COUNT(*) AS active_count
        FROM doctor_queue_entries
        WHERE status = 'IN_CONSULTATION'
        GROUP BY daily_queue_id
        HAVING COUNT(*) > 1
    ) AS violations;

    IF violating_queues IS NOT NULL THEN
        RAISE EXCEPTION
            'Cannot enforce one active consultation per queue; existing violations: %',
            violating_queues;
    END IF;
END
$$;

CREATE UNIQUE INDEX uq_queue_one_active_consultation
    ON doctor_queue_entries(daily_queue_id)
    WHERE status = 'IN_CONSULTATION';
