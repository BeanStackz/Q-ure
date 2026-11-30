
ALTER TABLE appointments
ADD COLUMN rescheduled_to_appointment_id UUID;

ALTER TABLE appointments
ADD CONSTRAINT fk_appointment_rescheduled_to
FOREIGN KEY (rescheduled_to_appointment_id)
REFERENCES appointments(id)
ON DELETE SET NULL;

CREATE INDEX idx_appointments_rescheduled_to
ON appointments(rescheduled_to_appointment_id);
