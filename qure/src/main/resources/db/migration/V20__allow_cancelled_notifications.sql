ALTER TABLE notification_outbox
    DROP CONSTRAINT chk_notification_status;

ALTER TABLE notification_outbox
    ADD CONSTRAINT chk_notification_status
        CHECK (
            status IN (
                'PENDING',
                'PROCESSING',
                'SENT',
                'RETRY_SCHEDULED',
                'FAILED',
                'CANCELLED'
            )
        );
